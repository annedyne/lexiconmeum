package com.annepolis.lexiconmeum.webapi.bff.textsearch.index;

import com.annepolis.lexiconmeum.webapi.bff.textsearch.domain.FormMatch;

import java.util.List;

public interface AutocompleteIndex {

    List<FormMatch> matchByPrefixWithFormLimit(String prefix, int limit);
    List<FormMatch> matchBySuffixWithFormLimit(String suffix, int limit);

    /** Returns form matches for at most {@code lexemeLimit} distinct lexemes whose forms start with {@code prefix}. */
    List<FormMatch> matchByPrefixWithLexemeLimit(String prefix, int lexemeLimit);

    /** Returns form matches for at most {@code lexemeLimit} distinct lexemes whose forms end with {@code suffix}. */
    List<FormMatch> matchBySuffixWithLexemeLimit(String suffix, int lexemeLimit);
}
