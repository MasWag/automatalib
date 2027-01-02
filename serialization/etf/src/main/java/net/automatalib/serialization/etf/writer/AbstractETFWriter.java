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

import java.io.OutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;
import java.util.regex.Pattern;

import net.automatalib.alphabet.Alphabet;
import net.automatalib.automaton.Automaton;
import net.automatalib.automaton.UniversalAutomaton;
import net.automatalib.automaton.UniversalDeterministicAutomaton;
import net.automatalib.automaton.concept.StateIDs;
import net.automatalib.automaton.concept.StateLocalInput;
import net.automatalib.automaton.graph.TransitionEdge;
import net.automatalib.common.util.IOUtil;
import net.automatalib.common.util.collection.CollectionUtil;
import net.automatalib.serialization.InputModelData;
import net.automatalib.serialization.InputModelSerializer;

/**
 * This class provides methods to write automata in LTSmin's ETF format.
 *
 * @see <a href="https://ltsmin.utwente.nl/assets/man/etf.html">the ETF format</a>
 */
public abstract class AbstractETFWriter<I, A extends Automaton<?, I, ?>> implements InputModelSerializer<I, A> {

    private static final Pattern IDENTIFIER = Pattern.compile("[a-zA-Z_][a-zA-Z_0-9]*");
    private static final Set<String> RESERVED =
            Set.of("id", "begin", "end", "state", "edge", "init", "sort", "trans", "map", "X", "U", "R");

    private final Labels<I, A> labels;

    /**
     * Creates a writer without predefined edge labels.
     */
    public AbstractETFWriter() {
        this(new Labels<>(Map.of(), (pw, data) -> {
            final Automaton<?, I, ?> model = data.model;
            writeAutomaton(pw, model, s -> data.alphabet, Map.of(), Map.of(), Map.of());
        }));
    }

    AbstractETFWriter(Labels<I, A> labels) {
        this.labels = labels;
    }

    static <S, I, T> Labels<I, UniversalAutomaton<S, I, T, ?, ?>> labels(
            Map<String, ? extends Function<S, ?>> stateLabels,
            Map<String, ? extends BiFunction<S, TransitionEdge<I, T>, ?>> transitionLabels) {
        checkLabels(Set.of(), stateLabels, transitionLabels);
        final Map<String, BiFunction<Integer, S, ?>> states = new LinkedHashMap<>();
        stateLabels.forEach((name, function) -> states.put(name, (id, state) -> function.apply(state)));
        final Map<String, BiFunction<S, TransitionEdge<I, T>, ?>> edges = new LinkedHashMap<>(transitionLabels);
        return new Labels<>(edges, (pw, data) ->
                writeAutomaton(pw, data.model, s -> data.alphabet, states, edges, Map.of()));
    }

    @SafeVarargs
    static Set<String> checkAdditionalLabels(Map<String, ?>... labels) {
        return checkLabels(Set.of("letter", "label", "input", "output"), labels);
    }

    @SafeVarargs
    private static Set<String> checkLabels(Set<String> reserved, Map<String, ?>... labels) {
        final Set<String> names = new HashSet<>();
        for (Map<String, ?> group : labels) {
            group.forEach((name, function) -> {
                if (!IDENTIFIER.matcher(name).matches() || RESERVED.contains(name) || reserved.contains(name) ||
                    "true".equalsIgnoreCase(name) || "false".equalsIgnoreCase(name) || !names.add(name)) {
                    throw new IllegalArgumentException("Invalid or duplicate ETF label '" + name + "'");
                }
                Objects.requireNonNull(function);
            });
        }
        return Set.copyOf(names);
    }

    /**
     * Writes UTF-8 without closing the caller's stream.
     *
     * @param os the output stream
     * @param model the automaton to write
     * @param inputs the alphabet
     */
    @Override
    public void writeModel(OutputStream os, A model, Alphabet<I> inputs) {
        try (PrintWriter pw = new PrintWriter(IOUtil.asNonClosingUTF8Writer(os))) {
            write(pw, model, inputs);
        }
    }

    /**
     * Write the full ETF.
     *
     * @param printWriter the Writer.
     * @param a the automaton to write.
     * @param inputs the alphabet.
     */
    protected final void write(PrintWriter printWriter, A a, Alphabet<I> inputs) {
        printWriter.println("begin state");
        printWriter.println("id:id");
        printWriter.println("end state");
        writeEdge(printWriter);
        writeETF(printWriter, a, inputs);
    }

    /**
     * Declares the edge columns in the order used by {@code writeETF} for transition values.
     *
     * @param printWriter the writer
     */
    protected void writeEdge(PrintWriter printWriter) {
        printWriter.println("begin edge");
        for (String name : labels.edges.keySet()) {
            printWriter.printf("%s:%s%n", name, name);
        }
        printWriter.println("end edge");
    }

    /**
     * Writes the remaining ETF sections after the state and edge declarations.
     *
     * @param printWriter the Writer.
     * @param a the automaton to write.
     * @param inputs the alphabet.
     */
    protected void writeETF(PrintWriter printWriter, A a, Alphabet<I> inputs) {
        labels.write.accept(printWriter, new InputModelData<>(a, inputs));
    }

    // Generic labels see the actual state and transition, including nondeterministic alternatives.
    static <S, I, T> void writeAutomaton(
            PrintWriter pw,
            Automaton<S, I, T> model,
            StateLocalInput<S, I> inputs,
            Map<String, BiFunction<Integer, S, ?>> states,
            Map<String, BiFunction<S, TransitionEdge<I, T>, ?>> edges,
            Map<String, ? extends Collection<?>> fixedSorts) {
        final StateIDs<S> ids = writeStructure(pw, model, inputs, (s, id) -> s, (t, id) -> t, edges, fixedSorts, false);
        writeStateLabels(pw, model.size(), states, IntUnaryOperator.identity(), ids::getState, fixedSorts);
    }

    // The deterministic writers expose original state ids and properties to label functions.
    // ETF state indices always refer to the model being serialized, even for a filtered copy.
    static <S, I, T, SP, TP, V> void writeDeterministic(
            PrintWriter pw,
            UniversalDeterministicAutomaton<S, I, T, SP, TP> model,
            Alphabet<I> inputs,
            Map<String, BiFunction<Integer, SP, ?>> states,
            Map<String, BiFunction<Integer, TransitionEdge<I, V>, ?>> edges,
            IntUnaryOperator stateIds,
            BiFunction<TP, Integer, V> edgeValue,
            Map<String, ? extends Collection<?>> fixedSorts,
            boolean writeFixedEdgesFirst) {
        final StateIDs<S> ids = writeStructure(pw,
                                               model,
                                               s -> inputs,
                                               (s, id) -> stateIds.applyAsInt(id),
                                               (t, target) -> edgeValue.apply(model.getTransitionProperty(t), target),
                                               edges,
                                               fixedSorts,
                                               writeFixedEdgesFirst);
        final IntFunction<SP> property = id -> model.getStateProperty(ids.getState(id));
        writeStateLabels(pw, model.size(), states, stateIds, property, fixedSorts);
    }

    private static <S, I, T, X, V> StateIDs<S> writeStructure(
            PrintWriter pw,
            Automaton<S, I, T> model,
            StateLocalInput<S, I> inputs,
            BiFunction<S, Integer, X> stateRef,
            BiFunction<T, Integer, V> edgeValue,
            Map<String, BiFunction<X, TransitionEdge<I, V>, ?>> transitionLabels,
            Map<String, ? extends Collection<?>> fixedSorts,
            boolean writeFixedEdgesFirst) {
        final StateIDs<S> ids = writeStates(pw, model);
        final Map<String, Map<Object, Integer>> domains = new LinkedHashMap<>();
        for (String name : transitionLabels.keySet()) {
            final Map<Object, Integer> domain = domain(fixedSorts, name);
            domains.put(name, domain);
            if (writeFixedEdgesFirst && fixedSorts.containsKey(name)) {
                writeSort(pw, name, domain.keySet());
            }
        }

        pw.println("begin trans");
        for (S state : model.getStates()) {
            final int sourceId = ids.getStateId(state);
            final X source = stateRef.apply(state, sourceId);
            for (I input : inputs.getLocalInputs(state)) {
                for (T transition : model.getTransitions(state, input)) {
                    final int targetId = ids.getStateId(model.getSuccessor(transition));
                    final V value = edgeValue.apply(transition, targetId);
                    final TransitionEdge<I, V> edge = new TransitionEdge<>(input, value);
                    pw.printf("%d/%d", sourceId, targetId);
                    transitionLabels.forEach((name, function) -> {
                        pw.print(' ');
                        pw.print(index(domains.get(name), function.apply(source, edge)));
                    });
                    pw.println();
                }
            }
        }
        pw.println("end trans");

        domains.forEach((name, domain) -> {
            if (!writeFixedEdgesFirst || !fixedSorts.containsKey(name)) {
                writeSort(pw, name, domain.keySet());
            }
        });
        return ids;
    }

    private static <P> void writeStateLabels(PrintWriter pw,
                                             int size,
                                             Map<String, BiFunction<Integer, P, ?>> stateLabels,
                                             IntUnaryOperator stateIds,
                                             IntFunction<P> property,
                                             Map<String, ? extends Collection<?>> fixedSorts) {
        stateLabels.forEach((name, function) -> {
            final Map<Object, Integer> domain = domain(fixedSorts, name);
            final int[] indices = new int[size];
            for (int id = 0; id < indices.length; id++) {
                indices[id] = index(domain, function.apply(stateIds.applyAsInt(id), property.apply(id)));
            }
            writeSort(pw, name, domain.keySet());
            pw.printf("begin map %s:%s%n", name, name);
            for (int id = 0; id < indices.length; id++) {
                pw.printf("%d %d%n", id, indices[id]);
            }
            pw.println("end map");
        });
    }

    private static Map<Object, Integer> domain(Map<String, ? extends Collection<?>> fixedSorts, String name) {
        final Map<Object, Integer> result = new LinkedHashMap<>();
        if (fixedSorts.containsKey(name)) {
            for (Object value : fixedSorts.get(name)) {
                index(result, value);
            }
        }
        return result;
    }

    private static int index(Map<Object, Integer> domain, Object value) {
        // LTSmin identifies ordinary values by their text. Explicit symbols retain their own positions.
        final Object key = value instanceof Symbol ? value : String.valueOf(value);
        return domain.computeIfAbsent(key, k -> domain.size());
    }

    private static <S> StateIDs<S> writeStates(PrintWriter pw, Automaton<S, ?, ?> model) {
        final StateIDs<S> ids = model.stateIDs();
        final Collection<S> initial = model.getInitialStates();
        if (initial.size() > 1) {
            throw new IllegalArgumentException("ETF supports only one initial state");
        }
        if (!initial.isEmpty()) {
            pw.println("begin init");
            pw.println(ids.getStateId(initial.iterator().next()));
            pw.println("end init");
        }

        writeSort(pw, "id", CollectionUtil.map(CollectionUtil.intRange(0, model.size()), ids::getState));
        return ids;
    }

    private static void writeSort(PrintWriter pw, String name, Collection<?> values) {
        pw.printf("begin sort %s%n", name);
        for (Object value : values) {
            writeValue(pw, String.valueOf(value));
        }
        pw.println("end sort");
    }

    private static void writeValue(PrintWriter pw, String value) {
        // ETF quoted strings only allow printable ASCII. Other chunks use hexadecimal bytes.
        for (int i = 0; i < value.length(); i++) {
            final char c = value.charAt(i);
            if (c < ' ' || c > '~') {
                pw.printf("#%s#%n", HexFormat.of().formatHex(value.getBytes(StandardCharsets.UTF_8)));
                return;
            }
        }
        pw.print('"');
        pw.print(value.replace("\\", "\\\\").replace("\"", "\\\""));
        pw.println('"');
    }

    // Each instance denotes a distinct entry in a sort, even when two entries have the same text.
    static final class Symbol {

        private final String text;

        Symbol(Object value) {
            this.text = String.valueOf(value);
        }

        @Override
        public String toString() {
            return text;
        }
    }

    // The edge declaration and the writer share the same ordered map for every export.
    record Labels<I, A>(Map<String, ?> edges, BiConsumer<PrintWriter, InputModelData<I, A>> write) {}
}
