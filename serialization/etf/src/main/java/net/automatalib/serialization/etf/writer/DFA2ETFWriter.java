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

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;

import net.automatalib.automaton.fsa.DFA;
import net.automatalib.automaton.graph.TransitionEdge;

/**
 * Write a DFA to ETF.
 *
 * @param <I> the input type
 */
public final class DFA2ETFWriter<I> extends AbstractETFWriter<I, DFA<?, I>> {

    private static final DFA2ETFWriter<?> INSTANCE = withLabels(Map.of(), Map.of());

    private final Map<String, BiFunction<Integer, Boolean, ?>> stateLabels;
    private final Map<String, BiFunction<Integer, TransitionEdge<I, Integer>, ?>> transitionLabels;
    private final Set<String> labelNames;

    private DFA2ETFWriter(Map<String, BiFunction<Integer, Boolean, ?>> stateLabels,
                          Map<String, BiFunction<Integer, TransitionEdge<I, Integer>, ?>> transitionLabels,
                          Set<String> labelNames,
                          IntUnaryOperator stateIds) {
        super(new Labels<>(transitionLabels, (pw, data) -> {
            final Map<String, Collection<?>> sorts =
                    Map.of("letter", data.alphabet, "label", List.of("reject", "accept"));
            writeDeterministic(pw, data.model, data.alphabet, stateLabels, transitionLabels, stateIds,
                               (unused, target) -> stateIds.applyAsInt(target), sorts, true);
        }));
        this.stateLabels = stateLabels;
        this.transitionLabels = transitionLabels;
        this.labelNames = labelNames;
    }

    @SuppressWarnings("unchecked")
    public static <I> DFA2ETFWriter<I> getInstance() {
        return (DFA2ETFWriter<I>) INSTANCE;
    }

    /**
     * Adds labels to the acceptance map and letter column. The transition of an edge is the successor id.
     *
     * @param stateLabels functions of the state id
     * @param transitionLabels functions of the source id, input and successor id
     * @param <I> input type
     * @return the configured writer
     */
    public static <I> DFA2ETFWriter<I> withLabels(
            Map<String, ? extends Function<Integer, ?>> stateLabels,
            Map<String, ? extends BiFunction<Integer, TransitionEdge<I, Integer>, ?>> transitionLabels) {
        final Set<String> names = checkAdditionalLabels(stateLabels, transitionLabels);
        final Map<String, BiFunction<Integer, Boolean, ?>> states = new LinkedHashMap<>();
        states.put("label", (id, accepting) -> accepting ? "accept" : "reject");
        stateLabels.forEach((name, function) -> states.put(name, (id, unused) -> function.apply(id)));
        final Map<String, BiFunction<Integer, TransitionEdge<I, Integer>, ?>> edges = new LinkedHashMap<>();
        edges.put("letter", (s, edge) -> edge.input());
        edges.putAll(transitionLabels);
        return new DFA2ETFWriter<>(states, edges, names, IntUnaryOperator.identity());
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
     * @param ids mapping from the serialized DFA's state ids to the original state ids used by the label functions
     * @return a writer for a renumbered copy of the DFA
     */
    public DFA2ETFWriter<I> withStateIds(IntUnaryOperator ids) {
        return new DFA2ETFWriter<>(stateLabels, transitionLabels, labelNames, ids);
    }
}
