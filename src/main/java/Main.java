import com.assemblyai.api.AssemblyAI;
import com.assemblyai.api.RealtimeTranscriber;
import com.assemblyai.api.resources.lemur.requests.LemurTaskParams;

import javax.sound.sampled.*;
import java.io.IOException;

import static java.lang.Thread.interrupted;

public final class Main {

    public static void main(String... args) throws IOException {
        Thread thread = new Thread(() -> {
            try {
                RealtimeTranscriber realtimeTranscriber = RealtimeTranscriber.builder()
                        .apiKey("API_KEY")
                        .sampleRate(16_000)
                        .onSessionBegins(sessionBegins -> System.out.println(
                                "Session opened with ID: " + sessionBegins.getSessionId()))
                        .disablePartialTranscripts()
                        .endUtteranceSilenceThreshold(1000)
                        .onFinalTranscript(
                                transcript -> {
                                    System.out.println("User: " + transcript.getText());
                                    String ai_res = getAIResponse(transcript.getText());
                                    System.out.println("AI Response: "+ai_res);
                                }
                        )
                        .onError(err -> System.out.println("Error: " + err.getMessage()))
                        .build();

                realtimeTranscriber.connect();

                AudioFormat format = new AudioFormat(16_000, 16, 1, true, false);
                DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);

                if (!AudioSystem.isLineSupported(info)) {
                    System.err.println("Audio line not supported");
                    return;
                }

                TargetDataLine microphone = (TargetDataLine) AudioSystem.getLine(info);
                microphone.open(format);
                microphone.start();

                byte[] buffer = new byte[1024];
                int bytesRead;

                System.out.println("Recording started. Speak into your microphone...");

                while (!interrupted() && (bytesRead = microphone.read(buffer, 0, buffer.length)) > 0) {
                    realtimeTranscriber.sendAudio(buffer);
                }

                microphone.stop();
                microphone.close();
                realtimeTranscriber.close();

            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        thread.start();

        System.out.println("Press Enter to stop recording...");
        System.in.read();
        thread.interrupt();

        try {
            thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("Recording stopped.");
    }

    private static String getAIResponse(String text) {
        try{
            AssemblyAI client = AssemblyAI.builder()
                    .apiKey("API_KEY")
                    .build();
            var response = client.lemur().task(LemurTaskParams.builder()
                    .prompt("")
                    .inputText(text)
                    .build()
            );
            return response.getResponse().replaceAll("<text>|</text>","")
                    .replaceAll("\\s+"," ");
        }catch (Exception e){
            System.err.println("Error Calling API: "+e.getMessage());
            return "ERR 19";
        }
    }
}