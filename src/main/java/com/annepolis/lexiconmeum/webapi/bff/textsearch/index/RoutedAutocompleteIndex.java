package com.annepolis.lexiconmeum.webapi.bff.textsearch.index;

import com.annepolis.lexiconmeum.shared.LexemeSink;
import com.annepolis.lexiconmeum.shared.model.Lexeme;
import com.annepolis.lexiconmeum.webapi.bff.textsearch.domain.FormMatch;
import com.annepolis.lexiconmeum.webapi.bff.textsearch.domain.SearchableFormsExtractor;
import com.github.benmanes.caffeine.cache.Cache;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

class RoutedAutocompleteIndex implements AutocompleteIndex, LexemeSink {

    private final AutocompleteIndexBackend prefixBackend;
    private final AutocompleteIndexBackend suffixBackend;

    private final SearchableFormsExtractor formsExtractor;
    private final Cache<String, List<FormMatch>> cache;

    public RoutedAutocompleteIndex(
            AutocompleteIndexBackend prefixBackend,
            AutocompleteIndexBackend suffixBackend,
            SearchableFormsExtractor formsExtractor,
            Cache<String, List<FormMatch>> cache
    ){
        this.prefixBackend = prefixBackend;
        this.suffixBackend = suffixBackend;
        this.formsExtractor = formsExtractor;
        this.cache = cache;
    }

    @Override
    public List<FormMatch> matchByPrefixWithFormLimit(String prefix, int limit) {
        String key = "P|" + limit + "|" + prefix;
        return cache.get(key, k -> prefixBackend.searchForMatchingFormsWithFormLimit(prefix, limit));
    }

    @Override
    public List<FormMatch> matchBySuffixWithFormLimit(String suffix, int limit) {
        String reversed = reverse(suffix);
        String key = "S|" + limit + "|" + reversed;
        return cache.get(key, k -> unreverse(suffixBackend.searchForMatchingFormsWithFormLimit(reversed, limit)));
    }

    @Override
    public List<FormMatch> matchByPrefixWithLexemeLimit(String prefix, int lexemeLimit) {
        String key = "LP|" + lexemeLimit + "|" + prefix;
        return cache.get(key, k -> prefixBackend.searchForMatchingFormsWithLexemeLimit(prefix, lexemeLimit));
    }

    @Override
    public List<FormMatch> matchBySuffixWithLexemeLimit(String suffix, int lexemeLimit) {
        String reversed = reverse(suffix);
        String key = "LS|" + lexemeLimit + "|" + reversed;
        return cache.get(key, k -> unreverse(suffixBackend.searchForMatchingFormsWithLexemeLimit(reversed, lexemeLimit)));
    }

    private static String reverse(String s) {
        return new StringBuilder(s).reverse().toString();
    }

    private static List<FormMatch> unreverse(List<FormMatch> matches) {
        return matches.stream()
                .filter(m -> m != null && m.form() != null && !m.form().isBlank())
                .map(m -> new FormMatch(reverse(m.form()), m.lexemeId()))
                .toList();
    }

    /**
     * Populate both backends with all searchable forms:
     */
    @Override
    public void accept(Lexeme lexeme) {
        if (lexeme == null) return;

        UUID id = lexeme.getId();
        if (id == null) return;

        var forms = new ArrayList<>(formsExtractor.getSearchableForms(lexeme));
        for (String form : forms) {
            if (form == null || form.isBlank()) continue;
            prefixBackend.insert(form, id);
            suffixBackend.insert(reverse(form), id);
        }
    }

}
