package com.cms.common.util;

import com.cms.common.constant.CommonConstants;
import lombok.Data;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * DFA（确定有限状态自动机）敏感词过滤引擎
 * 供模块四（评论互动风控与敏感词库）使用，支持并发安全的词库热刷新、替换(***)与直接拦截
 */
@Component
public class DfaFilterUtil {

    /** 词条规则定义 */
    @Data
    public static class WordRule {
        private String word;
        private String replaceChar;
        private int strategy;

        public WordRule(String word, String replaceChar, int strategy) {
            this.word = word;
            this.replaceChar = (replaceChar == null || replaceChar.isEmpty()) ? "***" : replaceChar;
            this.strategy = strategy;
        }
    }

    /** 过滤执行结果 */
    @Data
    public static class FilterResult {
        /** 是否被策略 2 直接拦截 */
        private boolean blocked;
        /** 替换后的安全文本 */
        private String filteredText;
        /** 命中的敏感词集合 */
        private Set<String> hitWords = new HashSet<>();
    }

    /** 字典树节点 */
    private static class TrieNode {
        final Map<Character, TrieNode> children = new HashMap<>();
        boolean isEnd;
        WordRule rule;
    }

    /** 使用 volatile 引用整体切换，保证词库热刷新线程安全无锁读取 */
    private volatile TrieNode root = new TrieNode();

    /**
     * 使用最新敏感词规则重建 DFA 字典树并原子替换
     */
    public void reload(Collection<WordRule> rules) {
        TrieNode newRoot = new TrieNode();
        if (rules != null) {
            for (WordRule rule : rules) {
                if (rule == null || rule.getWord() == null || rule.getWord().trim().isEmpty()) {
                    continue;
                }
                String word = rule.getWord().trim();
                TrieNode curr = newRoot;
                for (int i = 0; i < word.length(); i++) {
                    char ch = Character.toLowerCase(word.charAt(i));
                    curr = curr.children.computeIfAbsent(ch, k -> new TrieNode());
                }
                curr.isEnd = true;
                curr.rule = rule;
            }
        }
        this.root = newRoot;
    }

    /**
     * 对输入文本执行 DFA 扫描：
     * - 若命中任意 strategy = 2（拦截）词条，立即返回 blocked = true
     * - 若命中 strategy = 1（替换）词条，替换为对应的 replaceChar（默认 ***）
     */
    public FilterResult filter(String text) {
        FilterResult result = new FilterResult();
        if (text == null || text.isEmpty()) {
            result.setFilteredText(text);
            return result;
        }

        TrieNode snapshot = this.root;
        StringBuilder sb = new StringBuilder(text.length());
        int len = text.length();
        int i = 0;

        while (i < len) {
            TrieNode curr = snapshot;
            int matchLen = 0;
            WordRule matchedRule = null;

            for (int j = i; j < len; j++) {
                char ch = Character.toLowerCase(text.charAt(j));
                curr = curr.children.get(ch);
                if (curr == null) {
                    break;
                }
                if (curr.isEnd) {
                    matchLen = j - i + 1;
                    matchedRule = curr.rule;
                }
            }

            if (matchLen > 0 && matchedRule != null) {
                result.getHitWords().add(matchedRule.getWord());
                if (matchedRule.getStrategy() == CommonConstants.SENSITIVE_STRATEGY_BLOCK) {
                    result.setBlocked(true);
                    result.setFilteredText(text);
                    return result;
                }
                sb.append(matchedRule.getReplaceChar());
                i += matchLen;
            } else {
                sb.append(text.charAt(i));
                i++;
            }
        }

        result.setBlocked(false);
        result.setFilteredText(sb.toString());
        return result;
    }
}
