/* Copyright (C) 2013-2026 TU Dortmund University
 * This file is part of AutomataLib <https://automatalib.net>.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package net.automatalib.serialization.fsm.parser;

import java.io.IOException;
import java.io.Reader;
import java.io.StreamTokenizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

import net.automatalib.alphabet.Alphabet;
import net.automatalib.alphabet.impl.Alphabets;
import net.automatalib.automaton.transducer.impl.CompactMoore;
import net.automatalib.common.util.IOUtil;
import net.automatalib.exception.FormatException;
import net.automatalib.serialization.ModelDeserializer;

/**
 * Reads Moore machines from LTSmin FSM traces. The state vector contains the output and each edge carries an input.
 *
 * @param <I> input type
 * @param <O> output type
 */
public final class FSM2MooreParser<I, O> extends AbstractFSMParser<I> {

    private final CompactMoore<I, O> machine;
    private final Function<String, O> outputParser;
    private final List<String> outputs = new ArrayList<>();
    private int outputIndex = -1;

    private FSM2MooreParser(Alphabet<I> inputs, Function<String, I> inputParser, Function<String, O> outputParser) {
        super(inputs, inputParser);
        this.machine = new CompactMoore<>(inputs);
        this.outputParser = outputParser;
    }

    /**
     * Creates a parser for Moore traces with an input on each transition.
     *
     * @param inputs the input alphabet of the machine
     * @param inputParser conversion from FSM input strings
     * @param outputParser conversion from FSM state outputs
     * @param <I> input type
     * @param <O> output type
     * @return a reader for traces with an {@code output} state label
     */
    public static <I, O> ModelDeserializer<CompactMoore<I, O>> getParser(Collection<? extends I> inputs,
                                                                        Function<String, I> inputParser,
                                                                        Function<String, O> outputParser) {
        final Alphabet<I> alphabet = Alphabets.fromCollection(inputs);
        return is -> {
            final FSM2MooreParser<I, O> parser = new FSM2MooreParser<>(alphabet, inputParser, outputParser);
            try (Reader reader = IOUtil.asNonClosingUTF8Reader(is)) {
                parser.parse(reader);
            }
            return parser.machine;
        };
    }

    @Override
    protected void parseDataDefinition(StreamTokenizer tokens) throws IOException, FormatException {
        if (tokens.nextToken() == StreamTokenizer.TT_WORD && "output".equals(tokens.sval)) {
            // LTSmin may prepend properties of the Büchi automaton to the state vector.
            outputIndex = getPartLineNumber();
            if (tokens.nextToken() != '(' || tokens.nextToken() != StreamTokenizer.TT_WORD ||
                tokens.nextToken() != ')' || tokens.nextToken() != StreamTokenizer.TT_WORD) {
                throw new FSMFormatException("Invalid output declaration", tokens);
            }
            while (tokens.nextToken() == '"') {
                outputs.add(tokens.sval);
            }
            tokens.pushBack();
        }
    }

    @Override
    protected void checkDataDefinitions(StreamTokenizer tokens) throws FormatException {
        if (outputIndex < 0) {
            throw new FSMFormatException("Missing output state label", tokens);
        }
    }

    @Override
    protected void parseStateVector(StreamTokenizer tokens) throws IOException, FormatException {
        for (int i = 0; i < outputIndex; i++) {
            readIndex(tokens);
        }
        final int index = readIndex(tokens);
        if (index < 0 || index >= outputs.size()) {
            throw new FSMFormatException("Invalid output index", tokens);
        }
        machine.addState(outputParser.apply(outputs.get(index)));
    }

    @Override
    protected void checkStateVectors(StreamTokenizer tokens) throws FormatException {
        if (machine.size() == 0) {
            throw new FSMFormatException("Missing initial state", tokens);
        }
        machine.setInitialState(0);
    }

    @Override
    protected void parseTransition(StreamTokenizer tokens) throws IOException, FormatException {
        // Unlike the indices into the output sort, FSM transition endpoints are one-based.
        final int from = readIndex(tokens) - 1;
        final Integer to = readIndex(tokens) - 1;
        if (from < 0 || from >= machine.size() || to < 0 || to >= machine.size()) {
            throw new FSMFormatException("Invalid transition endpoint", tokens);
        }
        if (tokens.nextToken() != '"') {
            throw new FSMFormatException(EXPECT_STRING, tokens);
        }
        final I input = getInputParser().apply(tokens.sval);
        if (!machine.getInputAlphabet().containsSymbol(input)) {
            throw new FSMFormatException("Unknown input in Moore trace", tokens);
        }
        if (machine.getTransition(from, input) != null) {
            throw new FSMFormatException("Non-deterministic Moore transition", tokens);
        }
        machine.setTransition(from, input, to);
    }

    @Override
    protected void checkTransitions(StreamTokenizer tokens) throws FormatException {
        if (machine.getInitialState() == null) {
            throw new FSMFormatException("Missing FSM state vectors or transitions section", tokens);
        }
    }

    private static int readIndex(StreamTokenizer tokens) throws IOException, FormatException {
        if (tokens.nextToken() != StreamTokenizer.TT_WORD) {
            throw new FSMFormatException(EXPECT_NUMBER, tokens);
        }
        try {
            return Integer.parseInt(tokens.sval);
        } catch (NumberFormatException e) {
            throw new FSMFormatException(e, tokens);
        }
    }
}
