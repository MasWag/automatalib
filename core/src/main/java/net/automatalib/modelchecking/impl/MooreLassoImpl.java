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
package net.automatalib.modelchecking.impl;

import java.util.Collection;

import net.automatalib.automaton.transducer.MooreMachine;
import net.automatalib.common.util.collection.CollectionUtil;
import net.automatalib.modelchecking.Lasso.MooreLasso;
import net.automatalib.word.Word;

/**
 * Finite unfolding of a Moore lasso, including the output after the last input.
 *
 * @param <I> input type
 * @param <O> output type
 */
public class MooreLassoImpl<I, O> extends AbstractLasso<I, Word<O>> implements MooreLasso<I, O> {

    public MooreLassoImpl(MooreMachine<?, I, ?, O> automaton, Collection<? extends I> inputs, int unfoldTimes) {
        super(automaton, inputs, unfoldTimes);
    }

    @Override
    public Collection<Integer> getStates() {
        return CollectionUtil.intRange(0, getWord().length() + 1);
    }

    @Override
    public O getStateOutput(Integer state) {
        return getOutput().getSymbol(state);
    }

    @Override
    public Integer getSuccessor(Integer transition) {
        return transition;
    }
}
