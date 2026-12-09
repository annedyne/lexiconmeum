package com.annepolis.lexiconmeum.webapi.bff.textsearch.app;

import com.annepolis.lexiconmeum.shared.LexemeReader;
import com.annepolis.lexiconmeum.shared.model.Lexeme;
import com.annepolis.lexiconmeum.shared.model.LexemeBuilder;
import com.annepolis.lexiconmeum.shared.model.grammar.partofspeech.PartOfSpeech;
import com.annepolis.lexiconmeum.webapi.bff.textsearch.domain.FormMatch;
import com.annepolis.lexiconmeum.webapi.bff.textsearch.index.AutocompleteIndex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AutocompleteServiceTest {

    @Mock
    AutocompleteIndex routedAutocompleteIndex;

    @Test
    void testWordEnrichment(){
        AutocompleteService underTest = new AutocompleteService(routedAutocompleteIndex, new SuggestionMapper(),
                getLexemeProviderStub(List.of()), new CommonSuggestionParentExtractor());
        List<FormMatch> rawWords = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            FormMatch match = new FormMatch("test" + i, UUID.randomUUID() );
            rawWords.add(match);
        }
        List<SuggestionResponse> result = underTest.mapMatchesToSuggestionResponses(rawWords);
        assertNotNull(result);
    }

    @Test
    void skipsMatchesWithoutSuggestionParent(){
        Lexeme withParent = new LexemeBuilder("amo", PartOfSpeech.VERB, "1").build();
        Lexeme withoutParent = new LexemeBuilder("sum", PartOfSpeech.VERB, "1").build();
        SuggestionParentExtractor extractor = lexeme ->
                lexeme.equals(withParent) ? Optional.of("amāre") : Optional.empty();

        AutocompleteService underTest = new AutocompleteService(routedAutocompleteIndex, new SuggestionMapper(),
                getLexemeProviderStub(List.of(withParent, withoutParent)), extractor);

        List<SuggestionResponse> result = underTest.mapMatchesToSuggestionResponses(List.of(
                new FormMatch("amo", withParent.getId()),
                new FormMatch("sum", withoutParent.getId())
        ));

        assertEquals(1, result.size());
        assertEquals("amo", result.get(0).getWord());
        assertEquals("amāre", result.get(0).getSuggestionParent());
    }

    @Test
    void lexemesStartingWithReturnsOneItemPerLexeme(){
        Lexeme amo = new LexemeBuilder("amo", PartOfSpeech.VERB, "1").build();
        Lexeme amicus = new LexemeBuilder("amicus", PartOfSpeech.NOUN, "1").build();
        when(routedAutocompleteIndex.matchByPrefixWithLexemeLimit("am", 10)).thenReturn(List.of(
                new FormMatch("amamus", amo.getId()),
                new FormMatch("amant", amo.getId()),
                new FormMatch("amicus", amicus.getId())
        ));

        List<SuggestionResponse> result = rollupServiceFor(amo, amicus).getLexemesStartingWith("am", 10);

        assertEquals(List.of(amo.getId(), amicus.getId()),
                result.stream().map(SuggestionResponse::getLexemeId).toList());
    }

    @Test
    void lexemesStartingWithPrefersExactMatchIgnoringCaseAndDiacritics(){
        Lexeme amo = new LexemeBuilder("amo", PartOfSpeech.VERB, "1").build();
        when(routedAutocompleteIndex.matchByPrefixWithLexemeLimit("Amo", 10)).thenReturn(List.of(
                new FormMatch("amōmus", amo.getId()),
                new FormMatch("amō", amo.getId())
        ));

        List<SuggestionResponse> result = rollupServiceFor(amo).getLexemesStartingWith("Amo", 10);

        assertEquals(1, result.size());
        assertEquals("amō", result.get(0).getWord());
    }

    @Test
    void lexemesEndingWithReturnsOneItemPerLexemePreferringExactMatch(){
        Lexeme amo = new LexemeBuilder("amo", PartOfSpeech.VERB, "1").build();
        Lexeme amicus = new LexemeBuilder("amicus", PartOfSpeech.NOUN, "1").build();
        when(routedAutocompleteIndex.matchBySuffixWithLexemeLimit("amat", 10)).thenReturn(List.of(
                new FormMatch("redamat", amo.getId()),
                new FormMatch("amat", amo.getId()),
                new FormMatch("amicamat", amicus.getId())
        ));

        List<SuggestionResponse> result = rollupServiceFor(amo, amicus).getLexemesEndingWith("amat", 10);

        assertEquals(2, result.size());
        assertEquals("amat", result.stream()
                .filter(r -> r.getLexemeId().equals(amo.getId())).findFirst().orElseThrow().getWord());
    }

    private AutocompleteService rollupServiceFor(Lexeme... lexemes){
        return new AutocompleteService(routedAutocompleteIndex, new SuggestionMapper(),
                getLexemeProviderStub(List.of(lexemes)), lexeme -> Optional.of(lexeme.getLemma()));
    }

    LexemeReader getLexemeProviderStub(List<Lexeme> lexemes){
        Map<UUID, Lexeme> byId = lexemes.stream().collect(Collectors.toMap(Lexeme::getId, Function.identity()));
        return  new LexemeReader() {
            @Override
            public Optional<Lexeme> getLexemeIfPresent(UUID lemmaId) {
                return Optional.ofNullable(byId.get(lemmaId));
            }
            @Override
            public Lexeme getLexemeOfType(UUID lemmaId, PartOfSpeech expectedType) {
                return null;
            }

        };
    }
}
