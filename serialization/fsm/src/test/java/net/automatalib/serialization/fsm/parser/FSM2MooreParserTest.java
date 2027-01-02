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
package net.automatalib.serialization.fsm.parser;

import java.nio.charset.StandardCharsets;
import java.util.List;

import net.automatalib.automaton.transducer.impl.CompactMoore;
import net.automatalib.exception.FormatException;
import net.automatalib.serialization.ModelDeserializer;
import net.automatalib.word.Word;
import org.testng.Assert;
import org.testng.annotations.Test;

public class FSM2MooreParserTest {

    @Test
    public void testMooreTrace() throws Exception {
        final ModelDeserializer<CompactMoore<String, Integer>> parser =
                FSM2MooreParser.getParser(List.of("a"), s -> s, Integer::valueOf);
        // The extra columns come from the LTL product and a user-defined output projection.
        final String fsm = """
                ltl(0) buchi
                output(2) output "20" "10"
                phase(2) phase "2" "1"
                ---
                0 1 1
                1 0 0
                ---
                1 2 "a"
                """.stripTrailing();

        final CompactMoore<String, Integer> trace = parser.readModel(fsm.getBytes(StandardCharsets.UTF_8));
        Assert.assertEquals(trace.computeOutput(Word.fromLetter("a")), Word.fromSymbols(10, 20));
        final String invalid = fsm.replace("0 1 1", "0 2 1");
        Assert.assertThrows(FormatException.class, () -> parser.readModel(invalid.getBytes(StandardCharsets.UTF_8)));
    }
}
