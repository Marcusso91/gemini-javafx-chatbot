

public record ChatMessage(String sender, String text) {

    public boolean isUser() {
        return sender.equals("TE");
    }
}