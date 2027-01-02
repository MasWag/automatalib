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

import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

import net.automatalib.automaton.UniversalAutomaton;
import net.automatalib.automaton.graph.TransitionEdge;

/**
 * Writes an automaton with at most one initial state to ETF. Each named function defines one state map or edge
 * column. A transition function receives the source state and an edge containing the input and actual transition,
 * so it can distinguish nondeterministic transitions on the same input.
 *
 * @param <S> state type
 * @param <I> input type
 * @param <T> transition type
 */
public final class UniversalAutomaton2ETFWriter<S, I, T>
        extends AbstractETFWriter<I, UniversalAutomaton<S, I, T, ?, ?>> {

    /**
     * Uses the maps' iteration order for the labels. State and transition names must be distinct.
     *
     * @param stateLabels functions such as {@code Map.of("mode", model::getStateProperty)}
     * @param transitionLabels functions such as {@code Map.of("letter", (s, edge) -> edge.input())}
     */
    public UniversalAutomaton2ETFWriter(
            Map<String, ? extends Function<S, ?>> stateLabels,
            Map<String, ? extends BiFunction<S, TransitionEdge<I, T>, ?>> transitionLabels) {
        super(labels(stateLabels, transitionLabels));
    }
}
