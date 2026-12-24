package scrum.token;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum TokenType {
    Comment("\\#REVIEW.*|\\#SPRINTGOAL.*|\\#TEAM.*"),
    LineBreak("[\\n\\r]"),
    Whitespace("[\\s\\t]"),
    Keyword("(#INTENT|#END INTENT|ACCEPTANCE CRITERIA|END OF CRITERIA|I WANT TO DEFINE|END OF API|END OF ENDPOINT|END WHEN|EPIC|END OF EPIC|USER STORY|END OF STORY|ASK|SAY|IF|ELSE|ELSEIF|END IF|END OF ITERATION|end|scenario|RETURN ANSWER|I WANT TO ITERATE|FOR RANGE|by|break|next|API|ENDPOINT|BASE|METHOD|PATH|QUERY_PARAMS|RETURNS|ARE|WHEN|REQUEST|RESPOND|WITH)(?=\\s|$)"),
    GroupDivider("(USING \\[|TILL|\\[|\\]|\\,|\\{|}|[.]{2})"),
    Logical("(true|false)(?![\\p{L}\\p{M}\\p{N}_])"),
    Numeric("([-]?(?=[.]?[0-9])[0-9]*(?![.]{2})[.]?[0-9]*)"),
    Null("(null)(?![\\p{L}\\p{M}\\p{N}_])"),
    This("(this)(?![\\p{L}\\p{M}\\p{N}_])"),
    Text("\"([^\"]*+(?:\"\"[^\"]*+)*+)\""),
    Operator("(\\+|-|\\*|/{1,2}|%|>=|>|<=|<{1,2}|={1,2}|IS(?![\\p{L}\\p{M}\\p{N}_])|!=|!|:{2}|\\(|\\)|(NEW|AND|OR|ADDING)(?=\\s|$))"),
    Variable("[\\p{L}_][\\p{L}\\p{M}\\p{N}_]*");

    private final String regex;
}

