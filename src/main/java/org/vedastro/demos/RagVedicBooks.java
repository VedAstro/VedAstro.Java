package org.vedastro.demos;

import java.util.List;
import org.vedastro.Json;
import org.vedastro.VedAstroClient;

/**
 * DEMO: Semantic search of the classical texts (RAG).
 *
 * <p>USE CASE: ask a plain-English question and get the most relevant passages from works such
 * as Brihat Parashara Hora Shastra and Phaladeepika, with no exact keywords needed
 * <p>DIFFICULTY: Intermediate
 *
 * <p>This is the same retrieval step that powers VedAstro's own AI features. Feed the returned
 * passages into an LLM prompt to build a <em>cited</em> astrology chatbot.
 *
 * <p>RUN: {@code mvn -q exec:java -Dexec.mainClass=org.vedastro.demos.RagVedicBooks}
 */
public final class RagVedicBooks {

    private RagVedicBooks() {
    }

    public static void main(String[] args) throws InterruptedException {
        VedAstroClient client = DemoSupport.client();

        Object texts = client.calculate().getAvailableSourceTexts();
        System.out.println("Searchable texts:");
        for (Object text : Json.asList(texts)) {
            System.out.println("  - " + text);
        }

        DemoSupport.pace();

        // A natural-language question, not a keyword search.
        Object passages = client.calculate().searchSourceText("effects of Saturn in the 7th house");
        System.out.println();
        System.out.println("Most relevant passages:");
        for (Object item : Json.asList(passages)) {
            var passage = Json.asMap(item);
            double score = passage.get("score") instanceof Number number ? number.doubleValue() : 1.0;
            // A lower score is a closer match, so invert it into a relevance percentage.
            System.out.printf("%s p.%s (%.0f%%)%n",
                    passage.get("sourceName"), passage.get("pageNumber"), (1 - score) * 100);
            String text = Json.asString(passage.get("text"), "");
            System.out.println("   " + text.substring(0, Math.min(200, text.length())) + "...");
            System.out.println();
        }

        DemoSupport.pace();

        // Narrow to one book and tune the knobs.
        var options = new org.vedastro.calculate.Calculators.SearchSourceTextOptions();
        options.topK = 3;
        options.sourceName = "Hindu-Predictive-Astrology";
        options.contextSize = 800;
        Object focused = client.calculate().searchSourceText(
                "results of Jupiter aspecting the Moon", options);
        List<Object> hits = Json.asList(focused);
        System.out.println("Focused search returned " + hits.size() + " passage(s).");

        // BUILDING A CITED CHATBOT
        // 1. searchSourceText(question)
        // 2. number each hit and keep its book and page
        // 3. ask the model to answer using only those passages, citing [1], [2], ...
    }
}
