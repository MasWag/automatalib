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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import net.automatalib.alphabet.Alphabet;
import net.automatalib.automaton.DeterministicAutomaton;
import net.automatalib.automaton.concept.StateIDs;
import net.automatalib.automaton.graph.TransitionEdge;
import net.automatalib.automaton.transducer.MealyMachine;
import net.automatalib.common.util.Pair;

/**
 * Write a Mealy machine with alternating edge semantics.
 * Alternating means that a new edge (and state) is added to the LTS. So, instead of having two labels on one edge,
 * input and output are alternated. Having alternating edge semantics may change the outcomes of temporal formulae.
 *
 * @see <a href="http://rers-challenge.org/2017/index.php?page=problemDescS#">RERS 2017</a>
 *
 * @param <I> the input type
 * @param <O> the output type
 */
public final class Mealy2ETFWriterAlternating<I, O> extends AbstractETFWriter<I, MealyMachine<?, I, ?, O>> {

    private static final String LETTER = "letter";
    private static final Map<String, BiFunction<State, TransitionEdge<Symbol, State>, ?>> LABELS =
            Map.of(LETTER, (s, edge) -> edge.input());
    private static final Mealy2ETFWriterAlternating<?, ?> INSTANCE = new Mealy2ETFWriterAlternating<>();

    private Mealy2ETFWriterAlternating() {
        super(new Labels<>(LABELS, (pw, data) -> {
            final AlternatingAutomaton model = toAlternatingAutomaton(data.model, data.alphabet);
            writeAutomaton(pw, model, s -> s.transitions.keySet(), Map.of(), LABELS, Map.of(LETTER, model.letters()));
        }));
    }

    private static <S, I, T, O> AlternatingAutomaton toAlternatingAutomaton(MealyMachine<S, I, T, O> mealy,
                                                                            Alphabet<I> inputs) {
        final StateIDs<S> ids = mealy.stateIDs();
        final List<State> states = new ArrayList<>(mealy.size());
        for (int i = 0; i < mealy.size(); i++) {
            states.add(new State(String.valueOf(ids.getState(i))));
        }

        // Input and output letters occupy separate indices, even if they have the same spelling.
        final List<Symbol> letters = new ArrayList<>();
        for (I input : inputs) {
            letters.add(new Symbol(input));
        }
        final Map<O, Symbol> outputs = new LinkedHashMap<>();
        final Map<Pair<O, S>, State> intermediate = new HashMap<>();
        for (S source : mealy.getStates()) {
            final State from = states.get(ids.getStateId(source));
            for (int i = 0; i < inputs.size(); i++) {
                final T transition = mealy.getTransition(source, inputs.getSymbol(i));
                if (transition == null) {
                    continue;
                }

                final S target = mealy.getSuccessor(transition);
                final O output = mealy.getTransitionOutput(transition);
                // All transitions with the same output and successor share their second step.
                final State via = intermediate.computeIfAbsent(Pair.of(output, target), key -> {
                    final Symbol letter = outputs.computeIfAbsent(output, Symbol::new);
                    final State state = new State("(" + output + "," + target + ")");
                    state.transitions.put(letter, states.get(ids.getStateId(target)));
                    states.add(state);
                    return state;
                });
                from.transitions.put(letters.get(i), via);
            }
        }
        letters.addAll(outputs.values());
        final S initial = mealy.getInitialState();
        final State start = initial == null ? null : states.get(ids.getStateId(initial));
        return new AlternatingAutomaton(List.copyOf(states), start, letters);
    }

    @SuppressWarnings("unchecked")
    public static <I, O> Mealy2ETFWriterAlternating<I, O> getInstance() {
        return (Mealy2ETFWriterAlternating<I, O>) INSTANCE;
    }

    private static final class State {

        private final String name;
        private final Map<Symbol, State> transitions = new LinkedHashMap<>();

        State(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private record AlternatingAutomaton(List<State> states, State initial, List<Symbol> letters)
            implements DeterministicAutomaton<State, Symbol, State> {

        @Override
        public List<State> getStates() {
            return states;
        }

        @Override
        public State getInitialState() {
            return initial;
        }

        @Override
        public State getTransition(State state, Symbol input) {
            return state.transitions.get(input);
        }

        @Override
        public State getSuccessor(State transition) {
            return transition;
        }
    }
}
