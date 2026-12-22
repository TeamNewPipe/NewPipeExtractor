/*
 * SPDX-FileCopyrightText: 2026 NewPipe e.V. <https://newpipe-ev.de>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.extractor.services.youtube;

import org.mozilla.javascript.CompilerEnvirons;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Node;
import org.mozilla.javascript.Parser;
import org.mozilla.javascript.RhinoException;
import org.mozilla.javascript.Token;
import org.mozilla.javascript.ast.Assignment;
import org.mozilla.javascript.ast.AstNode;
import org.mozilla.javascript.ast.AstRoot;
import org.mozilla.javascript.ast.ExpressionStatement;
import org.mozilla.javascript.ast.FunctionCall;
import org.mozilla.javascript.ast.FunctionNode;
import org.mozilla.javascript.ast.Name;
import org.mozilla.javascript.ast.NewExpression;
import org.mozilla.javascript.ast.PropertyGet;
import org.mozilla.javascript.ast.StringLiteral;
import org.mozilla.javascript.ast.VariableInitializer;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.utils.JavaScript;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Finds the player's URL helper structurally and retains its enclosing player scope. The helper
 * constructs the URL, marks it with {@code alr=yes}, and transforms the supplied signature.
 * The player also initializes prototypes and shared tables outside that function, so copying only
 * its body is insufficient. Standalone calls are discarded except for prototype setup helpers.
 *
 * <p>The approach follows the player preprocessing used by yt-dlp's EJS solver and the structural
 * URL-helper matching used by YouTube.js. Source ranges from Rhino's abstract syntax tree (AST)
 * are used instead of reprinting the tree so that player syntax and literals remain unchanged.</p>
 */
final class YoutubeSignatureAstExtractor {
    private YoutubeSignatureAstExtractor() {
    }

    @Nonnull
    static String getDeobfuscationCode(@Nonnull final String javaScriptPlayerCode)
            throws ParsingException {
        try {
            final CompilerEnvirons environment = new CompilerEnvirons();
            environment.setLanguageVersion(Context.VERSION_ES6);
            final AstRoot root = new Parser(environment).parse(javaScriptPlayerCode, "player", 1);
            final List<FunctionNode> matches = new ArrayList<>();
            root.visit(node -> {
                if (node instanceof FunctionNode functionNode && isUrlHelper(functionNode)) {
                    matches.add(functionNode);
                }
                return true;
            });
            if (matches.size() != 1) {
                throw new ParsingException("Expected one player URL helper, found "
                        + matches.size());
            }

            final FunctionNode helper = matches.get(0);
            final String name = assignedName(helper);
            final FunctionNode wrapper = helper.getEnclosingFunction();
            if (name == null || wrapper == null || wrapper.getEnclosingFunction() != null
                    || helper.getParent().getEnclosingFunction() != wrapper) {
                throw new ParsingException("Unsupported player URL helper scope");
            }

            final AstNode body = wrapper.getBody();
            final Set<String> prototypeHelpers = findPrototypeHelpers(body);
            final StringBuilder output = new StringBuilder(javaScriptPlayerCode.length());
            output.append("""
                    if (typeof globalThis.XMLHttpRequest === "undefined") {
                        globalThis.XMLHttpRequest = {prototype: {}};
                    }
                    if (typeof globalThis.location === "undefined") {
                        globalThis.location = {hash:"", host:"www.youtube.com",
                            hostname:"www.youtube.com", href:"https://www.youtube.com/",
                            origin:"https://www.youtube.com", pathname:"/", port:"",
                            protocol:"https:", search:""};
                    }
                    if (typeof globalThis.document === "undefined") {
                        globalThis.document = Object.create(null);
                    }
                    if (typeof globalThis.navigator === "undefined") {
                        globalThis.navigator = Object.create(null);
                    }
                    if (typeof globalThis.self === "undefined") {
                        globalThis.self = globalThis;
                    }
                    if (typeof globalThis.window === "undefined") {
                        globalThis.window = globalThis;
                    }
                    """);

            int previous = 0;
            for (final Node child : body) {
                final AstNode statement = (AstNode) child;
                if (discardStatement(statement, prototypeHelpers)) {
                    final int start = statement.getAbsolutePosition();
                    output.append(javaScriptPlayerCode, previous, start);
                    previous = start + statement.getLength();
                }
            }
            final int endOfBody = body.getAbsolutePosition() + body.getLength() - 1;
            output.append(javaScriptPlayerCode, previous, endOfBody);
            output.append("\nglobalThis.")
                    .append(YoutubeSignatureUtils.DEOBFUSCATION_FUNCTION_NAME)
                    .append("=function(signature){var url=").append(name)
                    .append("""
                        ("https://www.youtube.com/", "s", encodeURIComponent(signature));
                        url.set("n", "");var proto=Object.getPrototypeOf(url);
                        var keys=Object.keys(proto).concat(Object.getOwnPropertyNames(proto));
                        for(var i=0;i<keys.length;i++){var key=keys[i];
                        if(key!=="constructor"&&key!=="set"&&key!=="get"&&key!=="clone")
                        {url[key]();break;}}return decodeURIComponent(url.get("s"));};
                    """.trim());
            output.append(javaScriptPlayerCode, endOfBody, javaScriptPlayerCode.length());
            final String result = output.toString();
            JavaScript.compileOrThrow(result);
            return result;
        } catch (final RhinoException | IllegalArgumentException e) {
            throw new ParsingException("Could not parse signature transformation from player", e);
        }
    }

    private static boolean isUrlHelper(final FunctionNode function) {
        if (function.getParams().size() < 3) {
            return false;
        }
        final boolean[] constructsUrl = {false};
        final boolean[] setsAlr = {false};
        function.getBody().visit(node -> {
            if (node instanceof FunctionNode) {
                return false;
            }
            if (node instanceof NewExpression newExpression) {
                final List<AstNode> args = newExpression.getArguments();
                if (args.size() >= 2 && isTrue(args.get(1))) {
                    constructsUrl[0] = true;
                }
            } else if (node instanceof FunctionCall call
                    && call.getTarget() instanceof PropertyGet propertyGet
                    && call.getArguments().size() == 2
                    && "set".equals(propertyGet.getProperty().getIdentifier())
                    && isString(call.getArguments().get(0), "alr")
                    && isString(call.getArguments().get(1), "yes")) {
                setsAlr[0] = true;
            }
            return true;
        });
        return constructsUrl[0] && setsAlr[0];
    }

    private static boolean isTrue(final AstNode node) {
        return node.getType() == Token.TRUE
                || node.getType() == Token.NOT && node.toSource().equals("!0");
    }

    private static boolean isString(final AstNode node, final String value) {
        return node instanceof StringLiteral stringLiteral
                && value.equals(stringLiteral.getValue());
    }

    private static String assignedName(final FunctionNode function) {
        final AstNode parent = function.getParent();
        if (parent instanceof Assignment assignment && assignment.getRight() == function) {
            return assignment.getLeft().toSource();
        }
        if (parent instanceof VariableInitializer variableInitializer) {
            return variableInitializer.getTarget().toSource();
        }
        return function.getName().isEmpty() ? null : function.getName();
    }

    private static Set<String> findPrototypeHelpers(final AstNode body) {
        final Set<String> names = new HashSet<>();
        for (final Node child : body) {
            if (!(child instanceof ExpressionStatement)) {
                continue;
            }
            final AstNode expression = ((ExpressionStatement) child).getExpression();
            if (!(expression instanceof Assignment assignment)
                    || !(assignment.getRight() instanceof FunctionNode function)) {
                continue;
            }
            final boolean[] setsPrototype = {false};
            function.getBody().visit(node -> {
                if (node instanceof FunctionNode) {
                    return false;
                }
                if (node instanceof Assignment) {
                    final AstNode left = ((Assignment) node).getLeft();
                    if (left instanceof PropertyGet && "prototype".equals(
                            ((PropertyGet) left).getProperty().getIdentifier())) {
                        setsPrototype[0] = true;
                    }
                }
                return true;
            });
            if (setsPrototype[0]) {
                names.add(assignment.getLeft().toSource());
            }
        }
        return names;
    }

    private static boolean discardStatement(final AstNode statement,
                                            final Set<String> prototypeHelpers) {
        if (!(statement instanceof ExpressionStatement)) {
            return false;
        }
        final AstNode expression = ((ExpressionStatement) statement).getExpression();
        if (expression instanceof FunctionCall && !(expression instanceof NewExpression)) {
            return !prototypeHelpers.contains(((FunctionCall) expression).getTarget().toSource());
        }
        return !(expression instanceof Assignment || expression instanceof StringLiteral
                || expression instanceof Name);
    }
}
