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
package net.automatalib.modelchecker.ltsmin.ltl;

import java.io.File;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;

import de.learnlib.tooling.annotation.builder.GenerateBuilder;
import net.automatalib.automaton.transducer.MooreMachine;
import net.automatalib.exception.FormatException;
import net.automatalib.modelchecker.ltsmin.LTSminLTLParser;
import net.automatalib.modelchecker.ltsmin.LTSminMoore;
import net.automatalib.modelchecking.Lasso.MooreLasso;
import net.automatalib.modelchecking.ModelCheckerLasso.MooreModelCheckerLasso;
import net.automatalib.modelchecking.impl.MooreLassoImpl;
import net.automatalib.serialization.etf.writer.Moore2ETFWriterIO;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * LTL model checker for Moore machines. A violation yields an ultimately periodic Moore trace.
 * The output at position zero belongs to the initial state.
 *
 * @param <I> input type
 * @param <O> output type
 * @see LTSminMoore
 */
public class LTSminLTLMoore<I, O>
        extends AbstractLTSminLTL<I, MooreMachine<?, I, ?, O>, MooreLasso<I, O>>
        implements MooreModelCheckerLasso<I, O, String>, LTSminMoore<I, O, MooreLasso<I, O>> {

    private final Function<String, O> string2Output;
    private final Moore2ETFWriterIO<I, O> writer;

    public LTSminLTLMoore(boolean keepFiles,
                          Function<String, I> string2Input,
                          Function<String, O> string2Output,
                          int minimumUnfolds,
                          double multiplier) {
        this(keepFiles, string2Input, string2Output, minimumUnfolds, multiplier, Map.of());
    }

    @GenerateBuilder(defaults = BuilderDefaults.class)
    public LTSminLTLMoore(boolean keepFiles,
                          Function<String, I> string2Input,
                          Function<String, O> string2Output,
                          int minimumUnfolds,
                          double multiplier,
                          Map<String, ? extends Function<? super O, ?>> outputLabels) {
        super(keepFiles, string2Input, minimumUnfolds, multiplier);
        this.string2Output = string2Output;
        this.writer = Moore2ETFWriterIO.withOutputLabels(outputLabels);
    }

    @Override
    public Function<String, O> getString2Output() {
        return string2Output;
    }

    @Override
    public Moore2ETFWriterIO<I, O> getETFWriter() {
        return writer;
    }

    @Override
    protected void verifyFormula(String formula) throws FormatException {
        LTSminLTLParser.requireValidIOFormula(formula, writer.getLabelNames());
    }

    @Override
    public @Nullable MooreLasso<I, O> findCounterExample(MooreMachine<?, I, ?, O> machine,
                                                         Collection<? extends I> inputs,
                                                         String property) {
        final File fsm = findCounterExampleFSM(machine, inputs, property);
        if (fsm == null) {
            return null;
        }
        return new MooreLassoImpl<>(readCounterExample(fsm, inputs), inputs, computeUnfolds(machine.size()));
    }
}
