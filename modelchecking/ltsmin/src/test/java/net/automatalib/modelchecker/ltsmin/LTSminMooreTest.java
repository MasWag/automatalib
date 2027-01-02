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

import java.util.Map;

import net.automatalib.alphabet.Alphabet;
import net.automatalib.alphabet.impl.Alphabets;
import net.automatalib.automaton.transducer.MooreMachine;
import net.automatalib.automaton.transducer.impl.CompactMoore;
import net.automatalib.modelchecker.ltsmin.ltl.AbstractLTSminLTL;
import net.automatalib.modelchecker.ltsmin.ltl.LTSminLTLMoore;
import net.automatalib.modelchecker.ltsmin.ltl.LTSminLTLMooreBuilder;
import net.automatalib.modelchecker.ltsmin.monitor.AbstractLTSminMonitor;
import net.automatalib.modelchecker.ltsmin.monitor.LTSminMonitorMoore;
import net.automatalib.modelchecker.ltsmin.monitor.LTSminMonitorMooreBuilder;
import net.automatalib.modelchecking.Lasso.MooreLasso;
import net.automatalib.word.Word;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

public class LTSminMooreTest {

    private final Alphabet<String> inputs = Alphabets.fromArray("a", "b");
    private final CompactMoore<String, Integer> machine = new CompactMoore<>(inputs);

    public LTSminMooreTest() {
        final Integer loop = machine.addState(20);
        final Integer initial = machine.addInitialState(10);
        machine.setTransition(initial, "a", loop);
        machine.setTransition(loop, "b", loop);
    }

    @Test
    public void testMonitor() {
        if (!LTSminUtil.supports(AbstractLTSminMonitor.REQUIRED_VERSION)) {
            throw new SkipException("LTSmin not installed in proper version");
        }
        final LTSminMonitorMoore<String, Integer> monitor = new LTSminMonitorMooreBuilder<String, Integer>()
                .withString2Input(s -> s)
                .withString2Output(Integer::valueOf)
                .withOutputLabels(Map.of("phase", o -> o / 10))
                .create();

        final String property = "[] (input == \"a\" -> (phase == \"1\" && X (output == \"20\")))";
        Assert.assertNull(monitor.findCounterExample(machine, inputs, property));
        final MooreMachine<?, String, ?, Integer> ce =
                monitor.findCounterExample(machine, inputs, "[] (phase == \"1\")");
        Assert.assertNotNull(ce);
        Assert.assertEquals(ce.computeOutput(Word.fromSymbols("a", "b")), Word.fromSymbols(10, 20, 20));
    }

    @Test
    public void testLasso() {
        if (!LTSminUtil.supports(AbstractLTSminLTL.REQUIRED_VERSION)) {
            throw new SkipException("LTSmin not installed in proper version");
        }
        final LTSminLTLMoore<String, Integer> checker = new LTSminLTLMooreBuilder<String, Integer>()
                .withString2Input(s -> s)
                .withString2Output(Integer::valueOf)
                .withOutputLabels(Map.of("phase", o -> o / 10))
                .create();

        Assert.assertNull(checker.findCounterExample(machine, inputs, "output == \"10\" && <> (phase == \"2\")"));
        final MooreLasso<String, Integer> ce = checker.findCounterExample(machine, inputs, "[] <> (phase == \"1\")");
        Assert.assertNotNull(ce);
        Assert.assertEquals(ce.getLoop(), Word.fromLetter("b"));
        Assert.assertEquals(ce.getOutput(), machine.computeOutput(ce.getWord()));
        Assert.assertEquals(ce.computeOutput(ce.getWord()), ce.getOutput());
        Assert.assertEquals(ce.size(), ce.getWord().length() + 1);
    }
}
