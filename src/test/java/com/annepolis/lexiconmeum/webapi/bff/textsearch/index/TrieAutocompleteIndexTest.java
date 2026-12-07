package com.annepolis.lexiconmeum.webapi.bff.textsearch.index;

import com.annepolis.lexiconmeum.ingest.wiktionary.JsonTestDataManager;
import com.annepolis.lexiconmeum.shared.model.Lexeme;
import com.annepolis.lexiconmeum.shared.model.LexemeBuilder;
import com.annepolis.lexiconmeum.shared.model.grammar.partofspeech.PartOfSpeech;
import com.annepolis.lexiconmeum.shared.model.inflection.Inflection;
import com.annepolis.lexiconmeum.webapi.bff.textsearch.domain.FormMatch;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;


class TrieAutocompleteIndexTest {

    @Test
    void constructorAssignsRoot(){

        TrieAutocompleteIndex underTest = new TrieAutocompleteIndex();
        assertNotNull(underTest.getRoot());
    }


    @Test
    void trieReturnsAllMatchingWordsGivenPrefix(){
        String prefix = "test";
        String word = prefix + "word";
        LexemeBuilder dLexemeBuilder = new LexemeBuilder(word, PartOfSpeech.NOUN, "1");
        Lexeme lexeme = dLexemeBuilder.build();

        LexemeBuilder cLexemeBuilder = new LexemeBuilder( word, PartOfSpeech.VERB, "1");
        Lexeme lexeme2 = cLexemeBuilder.build();

        TrieAutocompleteIndex underTest = new TrieAutocompleteIndex();
        underTest.insert(lexeme.getLemma(), lexeme.getId());
        underTest.insert(lexeme2.getLemma(), lexeme2.getId());

        List<FormMatch> results = underTest.searchForMatchingFormsWithFormLimit(prefix, 20);

        assertEquals(word, results.get(1).form());
        assertEquals( lexeme.getId(), results.get(1).lexemeId());

        assertEquals(word, results.get(0).form());
        assertEquals( lexeme2.getId(), results.get(0).lexemeId());
    }

    @Test
    void givenPrefixReturnsAllUniqueMatches() throws IOException {
        TrieAutocompleteIndex underTest = new TrieAutocompleteIndex();
        Lexeme lexeme = JsonTestDataManager.INSTANCE.getParsedNounLexeme("amicus", "testDataNoun.jsonl");
        for (Inflection inflection : lexeme.getInflections()){
            underTest.insert(inflection.getForm(), lexeme.getId());
        }
        List<FormMatch> results = underTest.searchForMatchingFormsWithFormLimit("amico", 20);
        assertEquals(3, results.size());
    }

    @Test
    void matchingIgnoresDiacritics() throws IOException {
        TrieAutocompleteIndex underTest = new TrieAutocompleteIndex();
        Lexeme lexeme = JsonTestDataManager.INSTANCE.getParsedNounLexeme("amicus", "testDataNoun.jsonl");
        for (Inflection inflection : lexeme.getInflections()){
            underTest.insert(inflection.getForm(), lexeme.getId());
        }
        List<FormMatch> results = underTest.searchForMatchingFormsWithFormLimit("amīcō", 20);
        assertEquals(3, results.size());
    }

    @Test
    void givenSuffixReturnsAllUniqueMatches() throws IOException {
        TrieAutocompleteIndex underTest = new TrieAutocompleteIndex();
        List<Lexeme> lexemes = getMixedPartOfSpeechTestLexemes();


        for(Lexeme lexeme : lexemes) {

            for (String word : lexeme.getInflections().stream().map(
                    inflection -> new StringBuilder(inflection.getForm()).reverse().toString()).toList()){
                underTest.insert(word, lexeme.getId());
            }
        }
        List<FormMatch> results = underTest.searchForMatchingFormsWithFormLimit(new StringBuilder("is").reverse().toString(), 50 );
        assertEquals(24, results.size());
    }

    @Test
    void lexemeSearchLimitCountsDistinctLexemesNotForms() {
        TrieAutocompleteIndex underTest = new TrieAutocompleteIndex();
        UUID amo = UUID.randomUUID();
        UUID amicus = UUID.randomUUID();
        UUID amor = UUID.randomUUID();
        for (String form : List.of("amo", "amas", "amat", "amamus", "amant")) {
            underTest.insert(form, amo);
        }
        underTest.insert("amicus", amicus);
        underTest.insert("amor", amor);

        List<FormMatch> results = underTest.searchForMatchingFormsWithLexemeLimit("am", 2);

        Set<UUID> lexemeIds = results.stream().map(FormMatch::lexemeId).collect(Collectors.toSet());
        assertEquals(Set.of(amo, amicus), lexemeIds);
    }

    public static List<Lexeme> getMixedPartOfSpeechTestLexemes() throws IOException {
        List<Lexeme> lexemes = new ArrayList<>();
        Lexeme noun = JsonTestDataManager.INSTANCE.getParsedNounLexeme("poculum", "testDataNoun.jsonl");
        lexemes.add(noun);

        Lexeme verb = JsonTestDataManager.INSTANCE.getParsedVerbLexeme("amo", "testDataVerb.jsonl");
        lexemes.add(verb);
        
        return lexemes;
    }

}
