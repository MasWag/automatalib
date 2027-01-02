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
import net.automatalib.automaton.transducer.impl.CompactMoore;
import org.testng.Assert;
import org.testng.annotations.Test;

public class Moore2ETFWriterIOTest {

    @Test
    public void testStateOutputs() {
        final Alphabet<String> inputs = Alphabets.fromArray("a");
        final CompactMoore<String, String> moore = new CompactMoore<>(inputs);
        final Integer terminal = moore.addState("yb");
        final Integer initial = moore.addInitialState("xa");
        moore.setTransition(initial, "a", terminal);

        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        Moore2ETFWriterIO.<String, String>withOutputLabels(Map.of("first", o -> o.charAt(0)))
                         .writeModel(out, moore, inputs);
        final String etf = out.toString(StandardCharsets.UTF_8);
        Assert.assertTrue(etf.contains("begin edge\ninput:input\nend edge"));
        Assert.assertTrue(etf.contains("begin init\n1\nend init"));
        Assert.assertTrue(etf.contains("begin trans\n1/0 0\nend trans"));
        Assert.assertTrue(etf.contains("begin sort output\n\"yb\"\n\"xa\"\nend sort"));
        Assert.assertTrue(etf.contains("begin map output:output\n0 0\n1 1\nend map"));
        Assert.assertTrue(etf.contains("begin sort first\n\"y\"\n\"x\"\nend sort"));
        Assert.assertTrue(etf.contains("begin map first:first\n0 0\n1 1\nend map"));
    }
}
