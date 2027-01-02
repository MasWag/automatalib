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
package net.automatalib.serialization.etf.writer;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;

import net.automatalib.automaton.graph.TransitionEdge;
import net.automatalib.automaton.transducer.MooreMachine;

/**
 * Writes a Moore machine with inputs on edges and outputs on states. The initial output is visible before any
 * input is consumed, and states without outgoing transitions retain their outputs.
 *
 * @param <I> the input type
 * @param <O> the output type
 */
public final class Moore2ETFWriterIO<I, O> extends AbstractETFWriter<I, MooreMachine<?, I, ?, O>> {

    private static final String INPUT = "input";
    private static final Moore2ETFWriterIO<?, ?> INSTANCE = withOutputLabels(Map.of());

    private final Set<String> labelNames;

    private Moore2ETFWriterIO(Map<String, BiFunction<Integer, O, ?>> stateLabels,
                              Map<String, BiFunction<Integer, TransitionEdge<I, Void>, ?>> transitionLabels,
                              Set<String> labelNames) {
        super(new Labels<>(transitionLabels, (pw, data) ->
                writeDeterministic(pw, data.model, data.alphabet, stateLabels, transitionLabels,
                                   IntUnaryOperator.identity(), (property, target) -> property,
                                   Map.of(INPUT, data.alphabet), false)));
        this.labelNames = labelNames;
    }

    @SuppressWarnings("unchecked")
    public static <I, O> Moore2ETFWriterIO<I, O> getInstance() {
        return (Moore2ETFWriterIO<I, O>) INSTANCE;
    }

    /**
     * Adds a state label for each function of the state output.
     *
     * @param labels functions from outputs to state label values
     * @param <I> input type
     * @param <O> output type
     * @return the configured writer
     */
    public static <I, O> Moore2ETFWriterIO<I, O> withOutputLabels(Map<String, ? extends Function<? super O, ?>> labels) {
        final Set<String> names = checkAdditionalLabels(labels);
        final Map<String, BiFunction<Integer, O, ?>> states = new LinkedHashMap<>();
        states.put("output", (id, output) -> output);
        labels.forEach((name, function) -> states.put(name, (id, output) -> function.apply(output)));
        return new Moore2ETFWriterIO<>(states, Map.of(INPUT, (s, edge) -> edge.input()), names);
    }

    /**
     * Returns the additional state label names allowed in formulae.
     *
     * @return the names of the configured output projections
     */
    public Set<String> getLabelNames() {
        return labelNames;
    }
}
