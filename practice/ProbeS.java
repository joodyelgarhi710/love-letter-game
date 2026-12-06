import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

public class ProbeS {
    public static void main (String[] args){
        try
        {
            System.out.println("Waiting for clients...");
            ServerSocket serverSocket = new ServerSocket(9806);// port number
            Socket socket = serverSocket.accept(); // it's waiting for incoming client connections and as soon as it gets a connection it turns it into a socket connection
            System.out.println("Connection established");
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));//first we need to read the string that came from the client and we don't want to read data from the keyboard but from the socket's input stream
            String str = in.readLine();
            PrintWriter out = new PrintWriter(socket.getOutputStream(),true);//output stream to send the data
            out.println("Server says: " + str);//str is the string we got from the client in the first place


        }
        catch (IOException e)
        {
            e.printStackTrace();

        }
    }
}
