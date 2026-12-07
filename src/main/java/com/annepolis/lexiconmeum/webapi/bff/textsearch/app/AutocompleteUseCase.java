package com.annepolis.lexiconmeum.webapi.bff.textsearch.app;

import java.util.List;

public interface AutocompleteUseCase {
    List<SuggestionResponse> getWordsStartingWith(String prefix, int limit);
    List<SuggestionResponse> getWordsEndingWith(String suffix, int limit);

    /** Returns one suggestion per lexeme for at most {@code lexemeLimit} lexemes with a form starting with {@code prefix}. */
    List<SuggestionResponse> getLexemesStartingWith(String prefix, int lexemeLimit);

    /** Returns one suggestion per lexeme for at most {@code lexemeLimit} lexemes with a form ending with {@code suffix}. */
    List<SuggestionResponse> getLexemesEndingWith(String suffix, int lexemeLimit);

}
