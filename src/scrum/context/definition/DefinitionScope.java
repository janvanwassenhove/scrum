package scrum.context.definition;

import lombok.Getter;
import lombok.Setter;
import scrum.statement.AcceptanceCriteria;
import scrum.exception.ImpedimentCode;
import scrum.exception.ScrumRuntimeException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class DefinitionScope {
    private final Set<ClassDefinition> classes;
    private final Set<FunctionDefinition> functions;
    private final Set<ApiDefinition> apis;
    @Getter
    private final DefinitionScope parent;

    /** The EPIC whose stories are defined here, or null. */
    @Getter
    @Setter
    private ClassDefinition epic;
    @Getter
    private final List<AcceptanceCriteria> criteria = new ArrayList<>();

    public DefinitionScope(DefinitionScope parent) {
        this.epic = parent == null ? null : parent.epic;
        this.classes = new LinkedHashSet<>();
        this.functions = new LinkedHashSet<>();
        this.apis = new LinkedHashSet<>();
        this.parent = parent;
    }

    public Set<ClassDefinition> getLocalClasses() {
        return Collections.unmodifiableSet(classes);
    }

    public Set<FunctionDefinition> getLocalFunctions() {
        return Collections.unmodifiableSet(functions);
    }

    public Set<ApiDefinition> getLocalApis() {
        return Collections.unmodifiableSet(apis);
    }

    /** A story of this EPIC itself. */
    public Optional<FunctionDefinition> findLocalFunction(String name) {
        return functions.stream().filter(t -> t.getName().equals(name)).findAny();
    }

    /** A story that can be run from here, or nothing. */
    public Optional<FunctionDefinition> findFunction(String name) {
        Optional<FunctionDefinition> local = findLocalFunction(name);
        return local.isPresent() || parent == null ? local : parent.findFunction(name);
    }

    public Optional<ClassDefinition> findClass(String name) {
        Optional<ClassDefinition> local = classes.stream().filter(t -> t.getName().equals(name)).findAny();
        return local.isPresent() || parent == null ? local : parent.findClass(name);
    }

    public ClassDefinition getClass(String name) {
        Optional<ClassDefinition> classDefinition = classes.stream()
                .filter(t -> t.getName().equals(name))
                .findAny();
        if (classDefinition.isPresent())
            return classDefinition.get();
        else if (parent != null)
            return parent.getClass(name);
        else
            throw buildNameException(String.format("EPIC (class) is not defined: %s", name));
    }

    public void addClass(ClassDefinition classDefinition) {
        classes.add(classDefinition);
    }

    public FunctionDefinition getFunction(String name) {
        Optional<FunctionDefinition> functionDefinition = functions.stream()
                .filter(t -> t.getName().equals(name))
                .findAny();
        if (functionDefinition.isPresent())
            return functionDefinition.get();
        else if (parent != null)
            return parent.getFunction(name);
        else
            throw buildNameException(String.format("USER STORY (function) is not defined: %s", name));
    }

    public void addFunction(FunctionDefinition functionDefinition) {
        functions.add(functionDefinition);
    }

    public ApiDefinition getApi(String name) {
        Optional<ApiDefinition> apiDefinition = apis.stream()
                .filter(t -> t.getName().equals(name))
                .findAny();
        if (apiDefinition.isPresent())
            return apiDefinition.get();
        else if (parent != null)
            return parent.getApi(name);
        else
            throw buildNameException(String.format("API is not defined: %s", name));
    }

    public void addApi(ApiDefinition apiDefinition) {
        apis.add(apiDefinition);
    }
    
    /**
     * Get all functions defined in this scope and parent scopes.
     */
    public Set<FunctionDefinition> getAllFunctions() {
        Set<FunctionDefinition> allFunctions = new HashSet<>(functions);
        if (parent != null) {
            allFunctions.addAll(parent.getAllFunctions());
        }
        return allFunctions;
    }
    
    /**
     * Get all functions recursively including those defined in class scopes.
     */
    public Set<FunctionDefinition> getAllFunctionsRecursive() {
        Set<FunctionDefinition> allFunctions = new HashSet<>(functions);
        
        // Add functions from all classes (EPIC scopes)
        for (ClassDefinition classDef : classes) {
            allFunctions.addAll(classDef.getDefinitionScope().getAllFunctions());
        }
        
        // Add from parent scope
        if (parent != null) {
            allFunctions.addAll(parent.getAllFunctionsRecursive());
        }
        
        return allFunctions;
    }
    
    private ScrumRuntimeException buildNameException(String message) {
        return ScrumRuntimeException.of(ImpedimentCode.SCRUM_RUNTIME_NAME_001, message);
    }
}
