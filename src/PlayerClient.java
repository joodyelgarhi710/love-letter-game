import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;


public class PlayerClient {

    public static void main(String[] args) {


        Socket socket;
        BufferedReader consoleInput;
        BufferedReader in;
        PrintWriter out;
        try {
            socket = new Socket("127.0.0.1", 9806); // This connects the player to the server running on localhost (the same computer) using port 9806.
            consoleInput = new BufferedReader(new InputStreamReader(System.in));
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);



            System.out.println("Connected to chat server.");

            System.out.println(in.readLine()); // The client waits for the server to ask for the player's name, and prints that prompt.
            String name = consoleInput.readLine();
            out.println(name); // The player’s name is sent to the server.

            Thread listenerThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    String serverMessage;
                    try {
                        while ((serverMessage = in.readLine()) != null) {
                            System.out.println(serverMessage);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            });



            listenerThread.start(); // Start the listener thread




            String userInput;
            while ((userInput = consoleInput.readLine()) != null) {
                out.println(userInput);
                if (userInput.equalsIgnoreCase("bye")) {
                    break;
                }
            }
            System.out.println("Disconnected from chat server.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
