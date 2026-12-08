/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package net.clementlevallois.stopwords;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/*
 * Copyright 2008-2013 Clement Levallois
 * SPDX-License-Identifier: MIT
 */
public class Stopwords {

    private static final String STOPWORDS_RESOURCE_DIR = "net/clementlevallois/umigon/stopwords";
    private static final String[] twitterStopWords = {"rt", "w/"};
    private static final String[] commonStopWords = {"and", "for", "nbsp", "http", "https", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "20", "25", "30", "40", "50", "100", "1000"};

    private static final Map<String, Map<String, Set<String>>> cache = new HashMap();
    private static final Map<String, Set<String>> cacheTwitter = new HashMap();

    public static void main(String args[]) {
        Map<String, Set<String>> stopWords = Stopwords.getStopWords("en");
        System.out.println(stopWords.toString());
    }

    public static synchronized Map<String, Set<String>> getStopWords(String singleLanguageCode) {
        String cacheKey = cacheKey(singleLanguageCode);
        if (cache.containsKey(cacheKey)) {
            return cache.get(cacheKey);
        }

        Set<String> stopWords = new HashSet();
        Set<String> shortStopWords = new HashSet();
        Map<String, Set<String>> pair = null;

        for (String commonStopWord : commonStopWords) {
            stopWords.add(commonStopWord);
            shortStopWords.add(commonStopWord);
        }
        for (String twitterStopWord : twitterStopWords) {
            stopWords.add(twitterStopWord);
            shortStopWords.add(twitterStopWord);
        }
        Path pathResource = resolveRequiredResource(singleLanguageCode + ".txt", "stopword list for language '" + singleLanguageCode + "'");
        loadLines(pathResource, stopWords);

        pathResource = resolveOptionalResource(singleLanguageCode + "_short.txt");
        if (Files.exists(pathResource)) {
            loadLines(pathResource, shortStopWords);
        }

        pair = new HashMap();
        pair.put("short", shortStopWords);
        pair.put("long", stopWords);
        cache.put(cacheKey, pair);

        return pair;
    }

    public static Set<String> getStopWordsUsefulInSentimentAnalysis(String lang) {

        Set<String> stopWords = new HashSet();
        Path pathResource = resolveOptionalResource(lang + "_stopword_sentiment.txt");
        if (Files.exists(pathResource)) {
            loadLines(pathResource, stopWords);
        }
        return stopWords;
    }

    public static Set<String> getScientificStopwordsInEnglish() {

        Set<String> stopWords = new HashSet();
        Path pathResource = resolveOptionalResource("scientificstopwords_en.txt");
        if (Files.exists(pathResource)) {
            loadLines(pathResource, stopWords);
        }
        return stopWords;
    }

    public static Set<String> getFirstNames(String languageTwoLetters) {

        Set<String> stopWords = new HashSet();
        Path pathResource = resolveOptionalResource("firstnames_" + languageTwoLetters + ".txt");
        if (Files.exists(pathResource)) {
            loadLines(pathResource, stopWords);
        }
        return stopWords;
    }

    public static Set<String> getScientificStopwordsInFrench() {

        Set<String> stopWords = new HashSet();
        Path pathResource = resolveOptionalResource("scientificstopwords_fr.txt");
        if (Files.exists(pathResource)) {
            loadLines(pathResource, stopWords);
        }
        return stopWords;
    }

    public static Set<String> getTwitterStopwords(boolean longList) {
        Set<String> words = new HashSet();
        Path pathResource = resolveOptionalResource("twitter_long.txt");
        if (Files.exists(pathResource)) {
            loadLines(pathResource, words);
        }
        pathResource = resolveOptionalResource("twitter_short.txt");
        if (Files.exists(pathResource)) {
            loadLines(pathResource, words);
        }
        return words;
    }

    public static Set<String> getStopwordsValidForAllLanguages() {
        Set<String> words = new HashSet();
        words.addAll(Arrays.asList(commonStopWords));
        words.addAll(Arrays.asList(twitterStopWords));

        Path pathResource = resolveOptionalResource("stopwords_all_languages.txt");
        if (Files.exists(pathResource)) {
            loadLines(pathResource, words);
        }
        return words;

    }

    public static void validateRequiredStopwordResources(String... languageCodes) {
        for (String languageCode : languageCodes) {
            if (languageCode == null || languageCode.isBlank()) {
                continue;
            }
            Map<String, Set<String>> stopWords = getStopWords(languageCode);
            int baselineSize = commonStopWords.length + twitterStopWords.length;
            if (stopWords.get("long").size() <= baselineSize) {
                throw new IllegalStateException("Stopword validation failed for language '" + languageCode
                        + "'. Only fallback common stopwords were loaded. Configure -Dumigon.static.files.dir "
                        + "or UMIGON_STATIC_FILES_DIR to point to a valid umigon-static-files root.");
            }
        }
    }

    static synchronized void clearCaches() {
        cache.clear();
        cacheTwitter.clear();
    }

    private static String cacheKey(String languageCode) {
        return ResourcePath.returnRootResources() + "::" + languageCode;
    }

    private static Path resolveRequiredResource(String fileName, String description) {
        String root = ResourcePath.returnRootResources();
        List<Path> candidates = buildCandidatePaths(root, fileName);
        for (Path candidate : candidates) {
            if (Files.exists(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Missing " + description
                + ". Configure -Dumigon.static.files.dir or UMIGON_STATIC_FILES_DIR to point to a valid "
                + "umigon-static-files root. Configured root: " + root + ". Checked: " + candidates);
    }

    private static Path resolveOptionalResource(String fileName) {
        String root = ResourcePath.returnRootResources();
        for (Path candidate : buildCandidatePaths(root, fileName)) {
            if (Files.exists(candidate)) {
                return candidate;
            }
        }
        return Path.of(root, "src/main/resources", STOPWORDS_RESOURCE_DIR, fileName);
    }

    private static List<Path> buildCandidatePaths(String root, String fileName) {
        Path rootPath = Path.of(root);
        String relativeStopwordPath = STOPWORDS_RESOURCE_DIR + "/" + fileName;
        List<Path> candidates = new ArrayList<>();
        candidates.add(rootPath.resolve("src/main/resources").resolve(relativeStopwordPath));
        candidates.add(rootPath.resolve("target/classes").resolve(relativeStopwordPath));
        candidates.add(rootPath.resolve(relativeStopwordPath));
        return candidates;
    }

    private static void loadLines(Path pathResource, Set<String> target) {
        try (Stream<String> lines = Files.lines(pathResource)) {
            lines.map(Stopwords::normalizeEntry)
                    .filter(l -> !l.isBlank())
                    .forEach(target::add);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read stopword resource: " + pathResource, e);
        }
    }

    private static String normalizeEntry(String value) {
        return value == null ? "" : value.replace("\uFEFF", "").trim();
    }

}
