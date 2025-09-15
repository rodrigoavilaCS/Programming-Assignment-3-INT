import java.io.*;
import java.net.*;
import java.util.Arrays;
import java.util.Scanner;

//command to install maven: sudo apt-get install maven
//make sure the directory is the project directory (../../Programming_Assignment_3)
//command to run client: mvn exec:java -Dexec.mainClass=weather_client -Dexec.args="Insert-HostName-Here Insert-PortNum-Here"

public class weather_client {
    public static void main(String[] args) throws IOException{
        //Flag to keep connection open
        boolean t = true;

        //Scanner to read input from client
        Scanner scanner = new Scanner(System.in);

        //Client socket connects to server welcome socket
        Socket s = null;

        //Allows for messages to come from server
        BufferedReader inFromServer = null;

        //Allows for messages to go out to server
        BufferedWriter outToServer = null;


        try
        {
            //Initialize client socket and buffers
            s = new Socket(args[0], Integer.parseInt(args[1]));
            inFromServer = new BufferedReader(new InputStreamReader(s.getInputStream()));
            outToServer = new BufferedWriter(new OutputStreamWriter(s.getOutputStream()));

            //Print out initial server contact message
            System.out.println(inFromServer.readLine());

            //Keeps client on, allows for sending multiple request
            while (t)
            {
                System.out.print("Location: ");
                //Gets command from user and sends it to server
                String userInput = scanner.nextLine();
                outToServer.write(userInput);
                /*New line ('\n') and flush are used in order to get the buffers to
                  print out the messages without having to fill up
                */
                outToServer.newLine();
                outToServer.flush();

                //Termination case
                if (userInput.equalsIgnoreCase("bye"))
                {
                    System.out.println(inFromServer.readLine());
                    System.out.println("Client: exit");
                    break;
                }
                else
                {
                    StringBuilder weatherForecast = new StringBuilder();
                    weatherForecast.append(inFromServer.readLine()).append("\n");
                    weatherForecast.append(inFromServer.readLine()).append("\n");
                    int i = 15;
                    while (i > 0)
                    {
                        weatherForecast.append(inFromServer.readLine()).append("\n");
                        i--;
                    }
                    System.out.println(weatherForecast.toString());
                }
            }
        }
        catch (IOException e)
        {
            throw new RuntimeException(e);
        }
        finally
        {
            //Takes care of all runaway processes
            if (s != null)
                s.close();

            if (inFromServer != null)
                inFromServer.close();

            if (outToServer != null)
                outToServer.close();
        }
    }
}
