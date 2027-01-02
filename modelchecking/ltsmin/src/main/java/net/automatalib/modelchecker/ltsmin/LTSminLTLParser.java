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

import java.io.StringReader;
import java.util.HashSet;
import java.util.Set;

import net.automatalib.automaton.fsa.DFA;
import net.automatalib.automaton.transducer.MealyMachine;
import net.automatalib.exception.FormatException;
import net.automatalib.serialization.etf.writer.DFA2ETFWriter;
import net.automatalib.serialization.etf.writer.Mealy2ETFWriterAlternating;
import net.automatalib.serialization.etf.writer.Mealy2ETFWriterIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A parser that verifies the syntax of LTL formulae of LTSmin.
 * <p>
 * The syntax definition is based on the grammar in the paper
 * <a href="https://doi.org/10.1007/978-3-662-46681-0_61">LTSmin: High-Performance
 * Language-Independent Model Checking</a>.
 * <p>
 * This parser offers two flavors of formulae which correspond to the two types of LTSmin model-checker currently
 * available in AutomataLib:
 * <ul>
 *     <li>'letter' checks that each register is named "letter". This is used by {@link DFA}-based hypotheses and {@link MealyMachine}-based hypotheses with alternating input/output labels.</li>
 *     <li>'io' checks that each register is named "input" or "output". This is used by {@link MealyMachine}-based hypotheses with synchronous labeling.</li>
 * </ul>
 * Overloads accepting a set of additional label names also allow those state and transition labels.
 */
public final class LTSminLTLParser {

    private static final Logger LOGGER = LoggerFactory.getLogger(LTSminLTLParser.class);

    private LTSminLTLParser() {}

    /**
     * Checks if the given formula adheres to LTSmin's expected format ('letter' flavor).
     *
     * @param formula
     *         the formula to parse / validate
     *
     * @return {@code formula}
     *
     * @throws FormatException
     *         if the formula does not adhere to LTSmin's expected format ('letter' flavor)
     * @see DFA2ETFWriter
     * @see Mealy2ETFWriterAlternating
     */
    public static String requireValidLetterFormula(String formula) throws FormatException {
        return requireValidLetterFormula(formula, Set.of());
    }

    /**
     * Checks a letter formula against the built-in and additional ETF labels.
     *
     * @param formula formula to validate
     * @param labels additional state and transition labels
     * @return the validated formula
     * @throws FormatException if the syntax is invalid or a referenced label is undeclared
     */
    public static String requireValidLetterFormula(String formula, Set<String> labels) throws FormatException {
        return requireValidFormula(formula, Set.of("letter"), labels);
    }

    /**
     * Checks if the given formula adheres to LTSmin's expected format ('letter' flavor).
     *
     * @param formula
     *         the formula to parse / validate
     *
     * @return {@code true} if the formula adheres to LTSmin's expected format ('letter' flavor), {@code false}
     * otherwise.
     *
     * @see DFA2ETFWriter
     * @see Mealy2ETFWriterAlternating
     */
    public static boolean isValidLetterFormula(String formula) {
        return isValidLetterFormula(formula, Set.of());
    }

    /**
     * Checks the syntax and declared label names of a letter formula.
     *
     * @param formula formula to validate
     * @param labels additional state and transition labels
     * @return whether the formula is valid
     */
    public static boolean isValidLetterFormula(String formula, Set<String> labels) {
        try {
            requireValidLetterFormula(formula, labels);
        } catch (FormatException fe) {
            LOGGER.debug("Couldn't parse formula", fe);
            return false;
        }

        return true;
    }

    /**
     * Checks if the given formula adheres to LTSmin's expected format ('io' flavor).
     *
     * @param formula
     *         the formula to parse / validate
     *
     * @return {@code formula}
     *
     * @throws FormatException
     *         if the formula does not adhere to LTSmin's expected format ('io' flavor)
     * @see Mealy2ETFWriterIO
     */
    public static String requireValidIOFormula(String formula) throws FormatException {
        return requireValidIOFormula(formula, Set.of());
    }

    /**
     * Checks an IO formula against the built-in and additional ETF labels.
     *
     * @param formula formula to validate
     * @param labels additional state and transition labels
     * @return the validated formula
     * @throws FormatException if the syntax is invalid or a referenced label is undeclared
     */
    public static String requireValidIOFormula(String formula, Set<String> labels) throws FormatException {
        return requireValidFormula(formula, Set.of("input", "output"), labels);
    }

    /**
     * Checks if the given formula adheres to LTSmin's expected format ('io' flavor).
     *
     * @param formula
     *         the formula to parse / validate
     *
     * @return {@code true} if the formula adheres to LTSmin's expected format ('io' flavor), {@code false} otherwise.
     *
     * @see Mealy2ETFWriterIO
     */
    public static boolean isValidIOFormula(String formula) {
        return isValidIOFormula(formula, Set.of());
    }

    /**
     * Checks the syntax and declared label names of an IO formula.
     *
     * @param formula formula to validate
     * @param labels additional state and transition labels
     * @return whether the formula is valid
     */
    public static boolean isValidIOFormula(String formula, Set<String> labels) {
        try {
            requireValidIOFormula(formula, labels);
        } catch (FormatException fe) {
            LOGGER.debug("Couldn't parse formula", fe);
            return false;
        }

        return true;
    }

    private static String requireValidFormula(String formula, Set<String> builtIns, Set<String> labels)
            throws FormatException {
        final Set<String> names = new HashSet<>(builtIns);
        names.addAll(labels);
        final InternalLTSminLTLParser parser = new InternalLTSminLTLParser(new StringReader(formula));
        try {
            parser.formula(names);
        } catch (ParseException | TokenMgrError e) {
            throw new FormatException("Given formula does not adhere to expected format", e);
        }
        return formula;
    }
}
