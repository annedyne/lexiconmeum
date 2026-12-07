package com.annepolis.lexiconmeum.webapi.bff.textsearch.app;

import com.annepolis.lexiconmeum.shared.LexemeReader;
import com.annepolis.lexiconmeum.shared.util.Utilities;
import com.annepolis.lexiconmeum.shared.model.Lexeme;
import com.annepolis.lexiconmeum.webapi.bff.textsearch.domain.FormMatch;
import com.annepolis.lexiconmeum.webapi.bff.textsearch.index.AutocompleteIndex;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Qualifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.List;
import java.util.Optional;

public class AutocompleteService implements AutocompleteUseCase {

    static final Logger logger = LogManager.getLogger(AutocompleteService.class);

    private final AutocompleteIndex index;
    private final SuggestionMapper suggestionMapper;
    private final LexemeReader lexemeReader;
    private final SuggestionParentExtractor suggestionParentExtractor;

    public AutocompleteService(AutocompleteIndex index,
                               SuggestionMapper suggestionMapper,
                               LexemeReader lexemeReader,
                               @Qualifier("defaultSuggestionParentExtractor") SuggestionParentExtractor suggestionParentExtractor) {

       this.index = index;
       this.suggestionMapper = suggestionMapper;
       this.lexemeReader = lexemeReader;
        this.suggestionParentExtractor = suggestionParentExtractor;
    }

    @Override
    public List<SuggestionResponse> getWordsStartingWith(String prefix, int limit) {
        List<FormMatch> matches = index.matchByPrefixWithFormLimit(prefix, limit);
        return mapMatchesToSuggestionResponses(matches);
    }

    @Override
    public List<SuggestionResponse> getWordsEndingWith(String suffix, int limit) {
        List<FormMatch> matches = index.matchBySuffixWithFormLimit(suffix, limit);

        return mapMatchesToSuggestionResponses(matches);
    }

    @Override
    public List<SuggestionResponse> getLexemesStartingWith(String prefix, int lexemeLimit) {
        List<FormMatch> matches = index.matchByPrefixWithLexemeLimit(prefix, lexemeLimit);
        return mapMatchesToSuggestionResponses(rollUpToLexemes(matches, prefix));
    }

    @Override
    public List<SuggestionResponse> getLexemesEndingWith(String suffix, int lexemeLimit) {
        List<FormMatch> matches = index.matchBySuffixWithLexemeLimit(suffix, lexemeLimit);
        return mapMatchesToSuggestionResponses(rollUpToLexemes(matches, suffix));
    }

    /**
     * Keeps one match per lexeme: the form that exactly matches the search input
     * (ignoring case and diacritics) if there is one, otherwise the first form found.
     */
    List<FormMatch> rollUpToLexemes(List<FormMatch> matches, String searchInput) {
        String target = normalizeForComparison(searchInput);
        Map<UUID, FormMatch> byLexeme = new LinkedHashMap<>();
        for (FormMatch match : matches) {
            if (match == null || match.lexemeId() == null || match.form() == null) continue;

            if (normalizeForComparison(match.form()).equals(target)) {
                byLexeme.put(match.lexemeId(), match);
            } else {
                byLexeme.putIfAbsent(match.lexemeId(), match);
            }
        }
        return new ArrayList<>(byLexeme.values());
    }

    private static String normalizeForComparison(String text) {
        return Utilities.normalizeDiacritics(text).toLowerCase(Locale.ROOT);
    }

    List<SuggestionResponse> mapMatchesToSuggestionResponses(List<FormMatch> matches) {
        return matches.stream()
                .filter(match -> match != null
                        && match.form() != null
                        && !match.form().isBlank()
                        && match.lexemeId() != null)
                .sorted(Comparator.comparing(match -> match.form().toLowerCase()))
                .map(match -> lexemeReader.getLexemeIfPresent(match.lexemeId())
                        .flatMap(lexeme -> toSuggestionResponse(match, lexeme)))
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<SuggestionResponse> toSuggestionResponse(FormMatch match, Lexeme lexeme) {
        Optional<String> parent = suggestionParentExtractor.getSuggestionParent(lexeme);
        if (parent.isEmpty()) {
            logger.debug("Skipping suggestion '{}': no suggestion parent for {}", match.form(), lexeme);
        }
        return parent.map(p ->
                suggestionMapper.toResponse(match.form(), match.lexemeId(), lexeme.getPartOfSpeech(), p));
    }
}
