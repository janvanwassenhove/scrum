package scrum.exception;

import lombok.Getter;

/**
 * Token exception for Scrum-inspired error reporting.
 * Represents an IMPEDIMENT discovered during lexical analysis.
 */
@Getter
public class TokenException extends ScrumLanguageException {
    private String fileName;
    private final int line;
    private final int column;
    private String snippet;
    private final String explanation;
    private final ImpedimentCode impedimentCode;
    
    // Legacy constructor for backward compatibility
    public TokenException(String message) {
        super(message);
        this.fileName = null;
        this.line = -1;
        this.column = -1;
        this.snippet = null;
        this.explanation = message;
        this.impedimentCode = ImpedimentCode.SCRUM_SYNTAX_TOKEN_001;
    }
    
    private TokenException(Builder builder) {
        super(builder.explanation);
        this.fileName = builder.fileName;
        this.line = builder.line;
        this.column = builder.column;
        this.snippet = builder.snippet;
        this.explanation = builder.explanation;
        this.impedimentCode = builder.impedimentCode;
    }
    
    /** A problem on a line of the program. */
    public static TokenException at(int line, String explanation) {
        return builder().line(line).explanation(explanation).impedimentCode(ImpedimentCode.SCRUM_SYNTAX_TOKEN_001).build();
    }

    /** Add the file and the text of the line, which the parser does not know. */
    public TokenException in(String fileName, String source) {
        this.fileName = fileName;
        if (snippet == null && line > 0) {
            snippet = source.lines().skip(line - 1L).findFirst().map(String::strip).orElse(null);
        }
        return this;
    }

    public static Builder builder() {
        return new Builder();
    }
    
    public static class Builder {
        private String fileName;
        private int line = -1;
        private int column = -1;
        private String snippet;
        private String explanation;
        private ImpedimentCode impedimentCode = ImpedimentCode.SCRUM_SYNTAX_TOKEN_001;
        
        public Builder fileName(String fileName) {
            this.fileName = fileName;
            return this;
        }
        
        public Builder line(int line) {
            this.line = line;
            return this;
        }
        
        public Builder column(int column) {
            this.column = column;
            return this;
        }
        
        public Builder snippet(String snippet) {
            this.snippet = snippet;
            return this;
        }
        
        public Builder explanation(String explanation) {
            this.explanation = explanation;
            return this;
        }
        
        public Builder impedimentCode(ImpedimentCode impedimentCode) {
            this.impedimentCode = impedimentCode;
            return this;
        }
        
        public TokenException build() {
            return new TokenException(this);
        }
    }
}
