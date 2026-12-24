package scrum;

import scrum.preprocessor.llm.LLMProvider;
import scrum.preprocessor.llm.Team;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/** "scrum --setup": helps to choose who writes the code for an #INTENT. */
class Setup {

    static void run(Team team, Scanner keyboard) throws IOException {
        List<String> names = new ArrayList<>(team.memberNames());
        System.out.println("Who may write the code for an #INTENT? SCRUM also works without AI.\n");
        System.out.println("Looking who is ready on this computer...\n");
        for (int i = 0; i < names.size(); i++) {
            LLMProvider provider = team.provider(names.get(i));
            System.out.printf("  %2d  %-11s %s%n", i + 1, names.get(i), provider.impediment().orElse("READY"));
        }
        System.out.println("""

                Your choice, in the order to ask them: numbers or names, such as  claude, ollama
                "auto" uses what runs on this computer. Press Enter to change nothing.""");
        while (true) {
            System.out.print("> ");
            String line = keyboard.hasNextLine() ? keyboard.nextLine().strip() : "";
            if (line.isEmpty()) {
                System.out.println("Nothing is changed.");
                return;
            }
            try {
                List<String> chosen = new ArrayList<>();
                for (String word : line.split("[,\\s]+")) {
                    if (word.matches("\\d{1,4}")) {
                        int number = Integer.parseInt(word);
                        if (number < 1 || number > names.size())
                            throw new IllegalArgumentException("There is no number " + number);
                        chosen.add(names.get(number - 1));
                    } else if (!word.isEmpty()) {
                        chosen.add(word);
                    }
                }
                team.saveOrder(chosen);
                System.out.println("\nSaved in " + team.getUserFile() + ": team=" + String.join(",", chosen));
                for (String name : chosen) {
                    if (!name.equalsIgnoreCase("auto"))
                        team.provider(team.canonicalName(name)).impediment()
                                .ifPresent(todo -> System.out.println("Still to do for " + name + ": " + todo));
                }
                if (team.chosenByEnvironment() != null)
                    System.out.println("Note: " + team.chosenByEnvironment() + " is set on this computer, and it wins from this choice.");
                System.out.println("SCRUM never asks for an API key here: keys stay in environment variables.");
                return;
            } catch (IllegalArgumentException problem) {
                System.out.println(problem.getMessage() + "\nTry again, or press Enter to stop.");
            }
        }
    }
}
