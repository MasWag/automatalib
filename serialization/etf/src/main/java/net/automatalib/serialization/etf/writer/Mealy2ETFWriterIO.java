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
import net.automatalib.automaton.transducer.MealyMachine;

/**
 * Write a Mealy machine with synchronous IO semantics.
 *
 * @param <I> the input type
 * @param <O> the output type
 */
public final class Mealy2ETFWriterIO<I, O> extends AbstractETFWriter<I, MealyMachine<?, I, ?, O>> {

    private static final Mealy2ETFWriterIO<?, ?> INSTANCE = withOutputLabels(Map.of());

    private final Map<String, BiFunction<Integer, Void, ?>> stateLabels;
    private final Map<String, BiFunction<Integer, TransitionEdge<I, O>, ?>> transitionLabels;
    private final Set<String> labelNames;

    private Mealy2ETFWriterIO(Map<String, BiFunction<Integer, Void, ?>> stateLabels,
                              Map<String, BiFunction<Integer, TransitionEdge<I, O>, ?>> transitionLabels,
                              Set<String> labelNames,
                              IntUnaryOperator stateIds) {
        super(new Labels<>(transitionLabels, (pw, data) ->
                writeDeterministic(pw, data.model, data.alphabet, stateLabels, transitionLabels, stateIds,
                                   (output, target) -> output, Map.of("input", data.alphabet), false)));
        this.stateLabels = stateLabels;
        this.transitionLabels = transitionLabels;
        this.labelNames = labelNames;
    }

    @SuppressWarnings("unchecked")
    public static <I, O> Mealy2ETFWriterIO<I, O> getInstance() {
        return (Mealy2ETFWriterIO<I, O>) INSTANCE;
    }

    /**
     * Adds an edge label for each function of the transition output. For example,
     * {@code Map.of("first", o -> o.charAt(0))} exposes the first character of a string output.
     *
     * @param labels functions from outputs to edge label values
     * @param <I> input type
     * @param <O> output type
     * @return the configured writer
     */
    public static <I, O> Mealy2ETFWriterIO<I, O> withOutputLabels(Map<String, ? extends Function<? super O, ?>> labels) {
        return withLabels(Map.of(), Map.of(), labels);
    }

    /**
     * Adds labels to the input and output columns. The transition of an edge is the Mealy output.
     *
     * @param stateLabels functions of the state id
     * @param transitionLabels functions of the source id, input and output
     * @param outputLabels functions of the output alone
     * @param <I> input type
     * @param <O> output type
     * @return the configured writer
     */
    public static <I, O> Mealy2ETFWriterIO<I, O> withLabels(
            Map<String, ? extends Function<Integer, ?>> stateLabels,
            Map<String, ? extends BiFunction<Integer, TransitionEdge<I, O>, ?>> transitionLabels,
            Map<String, ? extends Function<? super O, ?>> outputLabels) {
        final Set<String> names = checkAdditionalLabels(stateLabels, transitionLabels, outputLabels);
        final Map<String, BiFunction<Integer, Void, ?>> states = new LinkedHashMap<>();
        stateLabels.forEach((name, function) -> states.put(name, (id, unused) -> function.apply(id)));
        final Map<String, BiFunction<Integer, TransitionEdge<I, O>, ?>> edges = new LinkedHashMap<>();
        // The FSM counterexample reader expects input and output in the first two columns.
        edges.put("input", (s, edge) -> edge.input());
        edges.put("output", (s, edge) -> edge.transition());
        edges.putAll(transitionLabels);
        outputLabels.forEach((name, function) -> edges.put(name, (s, edge) -> function.apply(edge.transition())));
        return new Mealy2ETFWriterIO<>(states, edges, names, IntUnaryOperator.identity());
    }

    /**
     * Returns the additional label names allowed in formulae.
     *
     * @return the names of the configured state and transition labels
     */
    public Set<String> getLabelNames() {
        return labelNames;
    }

    /**
     * Adapts label functions to the state numbering of a filtered copy.
     *
     * @param ids mapping from the serialized machine's state ids to the original state ids used by the label functions
     * @return a writer for a renumbered copy of the machine
     */
    public Mealy2ETFWriterIO<I, O> withStateIds(IntUnaryOperator ids) {
        return new Mealy2ETFWriterIO<>(stateLabels, transitionLabels, labelNames, ids);
    }
}
