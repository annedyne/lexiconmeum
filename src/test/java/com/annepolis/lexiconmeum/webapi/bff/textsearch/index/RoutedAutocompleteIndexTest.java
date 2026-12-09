package com.annepolis.lexiconmeum.webapi.bff.textsearch.index;

import com.annepolis.lexiconmeum.webapi.bff.textsearch.domain.FormMatch;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RoutedAutocompleteIndexTest {

    @Test
    void cachedResultForSmallerLimitIsNotReusedForLargerLimit() {
        TrieAutocompleteIndex prefixTrie = new TrieAutocompleteIndex();
        prefixTrie.insert("amicus", UUID.randomUUID());
        prefixTrie.insert("amo", UUID.randomUUID());
        prefixTrie.insert("amor", UUID.randomUUID());

        RoutedAutocompleteIndex underTest = new RoutedAutocompleteIndex(
                prefixTrie, new TrieAutocompleteIndex(), lexeme -> Set.of(), Caffeine.newBuilder().build());

        List<FormMatch> small = underTest.matchByPrefixWithFormLimit("am", 1);
        List<FormMatch> large = underTest.matchByPrefixWithFormLimit("am", 3);

        assertEquals(1, small.size());
        assertEquals(3, large.size());
    }
}
