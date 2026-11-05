import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

public class driveLetterTest {

    public static ArrayList<String> getAvailableDriveLetters() throws IOException {

        //creating aray for the available drive letters
        ArrayList<String> availableLetters = new ArrayList<>();

        //adding available letters to the availableLetters array
        for (char letter = 'A'; letter <= 'Z'; letter++) {
            availableLetters.add(String.valueOf(letter));
        }

        //lists all of the drives currently on the system
        File[] roots = File.listRoots();

        //throws error if no drives can be found
        if (roots == null) {
            throw new IOException("Could not read the system drives.");
        }

        //removes any drive letters already in use on the system
        for (File root : roots) {
            String usedLetter = String.valueOf(
                Character.toUpperCase(root.getPath().charAt(0))
            );

            availableLetters.remove(usedLetter);
        }

        return availableLetters;
    }

    // Optional: still allows this class to run separately
    public static void main(String[] args) throws IOException {
        Files.writeString(
            Path.of("driveLetters.txt"),
            String.join("\n", getAvailableDriveLetters())
        );
    }
}