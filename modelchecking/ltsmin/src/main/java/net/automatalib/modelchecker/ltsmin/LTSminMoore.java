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
package net.automatalib.modelchecker.ltsmin;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.function.Function;

import net.automatalib.alphabet.Alphabet;
import net.automatalib.alphabet.impl.Alphabets;
import net.automatalib.automaton.transducer.MooreMachine;
import net.automatalib.automaton.transducer.impl.CompactMoore;
import net.automatalib.exception.FormatException;
import net.automatalib.exception.ModelCheckingException;
import net.automatalib.modelchecking.ModelChecker.MooreModelChecker;
import net.automatalib.serialization.etf.writer.Moore2ETFWriterIO;
import net.automatalib.serialization.fsm.parser.FSM2MooreParser;
import net.automatalib.util.automaton.copy.AutomatonCopyMethod;
import net.automatalib.util.automaton.copy.AutomatonLowLevelCopy;

/**
 * LTSmin integration for Moore machines. Each step pairs the source state's {@code output} and its
 * projected labels with the outgoing {@code input}. Use {@code X} to refer to the next state's output.
 * For example, {@code [] (input == "start" -> X (output == "running"))} constrains the output after
 * a start input. LTSmin checks outgoing steps, so a deadlock does not introduce an extra observation.
 * <p>
 * Use printable ASCII input and output names without double quotes for LTSmin 3.1. Its FSM converter
 * replaces embedded double quotes with pairs of single quotes and cannot convert hexadecimal ETF chunks.
 *
 * @param <I> input type
 * @param <O> output type
 * @param <R> counterexample type
 */
public interface LTSminMoore<I, O, R> extends LTSmin<I, MooreMachine<?, I, ?, O>, R>, MooreModelChecker<I, O, String, R> {

    /**
     * Returns the writer configured with this checker's output projections.
     *
     * @return the ETF writer
     */
    Moore2ETFWriterIO<I, O> getETFWriter();

    /**
     * Returns the function for decoding outputs from the counterexample.
     *
     * @return the output parser
     */
    Function<String, O> getString2Output();

    @Override
    default void automaton2ETF(MooreMachine<?, I, ?, O> machine, Collection<? extends I> inputs, File etf)
            throws IOException {
        if (machine.getInitialState() == null) {
            throw new ModelCheckingException("Moore machine has no initial state");
        }
        // LTSmin's FSM converter requires the initial state to have index zero.
        final Alphabet<I> alphabet = Alphabets.fromCollection(inputs);
        alphabet.forEach(LTSminMoore::checkTraceSymbol);
        final CompactMoore<I, O> copy = new CompactMoore<>(alphabet);
        AutomatonLowLevelCopy.copy(AutomatonCopyMethod.BFS,
                                   machine,
                                   alphabet,
                                   copy,
                                   LTSminMoore::checkTraceSymbol,
                                   Function.identity());
        getETFWriter().writeModel(etf, copy, alphabet);
    }

    private static <T> T checkTraceSymbol(T symbol) {
        // Avoid silently returning a different symbol after conversion to FSM.
        if (String.valueOf(symbol).indexOf('"') >= 0) {
            throw new ModelCheckingException("LTSmin cannot preserve double quotes in FSM trace symbols: " + symbol);
        }
        return symbol;
    }

    /**
     * Reads the counterexample and removes the temporary FSM unless file retention was requested.
     *
     * @param fsm the trace produced by LTSmin
     * @param inputs input alphabet of the hypothesis
     * @return the Moore trace, including its initial state output
     */
    default CompactMoore<I, O> readCounterExample(File fsm, Collection<? extends I> inputs) {
        try {
            return FSM2MooreParser.getParser(inputs, getString2Input(), getString2Output()).readModel(fsm);
        } catch (IOException | FormatException e) {
            throw new ModelCheckingException(e);
        } finally {
            if (!isKeepFiles() && !fsm.delete()) {
                AbstractLTSmin.logFileWarning(fsm);
            }
        }
    }
}
