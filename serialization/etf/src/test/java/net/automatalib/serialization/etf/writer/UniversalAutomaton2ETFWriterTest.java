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

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import net.automatalib.alphabet.Alphabet;
import net.automatalib.alphabet.impl.Alphabets;
import net.automatalib.automaton.fsa.impl.CompactNFA;
import org.testng.Assert;
import org.testng.annotations.Test;

public class UniversalAutomaton2ETFWriterTest {

    @Test
    public void testStateAndTransitionLabels() {
        final Alphabet<String> inputs = Alphabets.fromArray("a");
        final CompactNFA<String> nfa = new CompactNFA<>(inputs);
        final Integer initial = nfa.addInitialState(false);
        final Integer other = nfa.addState(true);
        nfa.addTransition(initial, "a", initial);
        nfa.addTransition(initial, "a", other);

        final UniversalAutomaton2ETFWriter<Integer, String, Integer> writer =
                new UniversalAutomaton2ETFWriter<>(Map.of("finalState", nfa::isAccepting),
                                                   Map.of("step", (s, edge) -> s + edge.input() + edge.transition()));
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        writer.writeModel(out, nfa, inputs);
        final String etf = out.toString(StandardCharsets.UTF_8);
        Assert.assertTrue(etf.contains("begin edge\nstep:step\nend edge"));
        Assert.assertTrue(etf.contains("begin trans\n0/0 0\n0/1 1\nend trans"));
        Assert.assertTrue(etf.contains("begin sort step\n\"0a0\"\n\"0a1\"\nend sort"));
        Assert.assertTrue(etf.contains("begin map finalState:finalState\n0 0\n1 1\nend map"));
    }
}
