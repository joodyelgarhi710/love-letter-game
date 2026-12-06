import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

public class ProbeGS {
    public static void main(String[] args) {
        try{
            System.out.println("Waiting for players...");
            ServerSocket serverSocket = new ServerSocket(9806);
            Socket socket = serverSocket.accept();
            System.out.println("Connection established");
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            String name = in.readLine();
            PrintWriter out = new PrintWriter(socket.getOutputStream(),true);
            out.println("Welcome " + name);
        }
        catch (IOException e)
        {
            e.printStackTrace();
        }
    }
}
