import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ProbeP {
    public static void main(String[] args) {
        try{
            System.out.println("Player 1 started");
            Socket socket = new Socket("localhost",9806);
            BufferedReader nameInput = new BufferedReader(new InputStreamReader(System.in));
            System.out.println("Enter your name!");
            String name = nameInput.readLine();
            PrintWriter out = new PrintWriter(socket.getOutputStream(),true);
            out.println(name);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            System.out.println(in.readLine());
        }
        catch (IOException e)
        {
            e.printStackTrace();
        }
    }
}
