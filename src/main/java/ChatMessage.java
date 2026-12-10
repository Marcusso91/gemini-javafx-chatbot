

public record ChatMessage(String sender, String text) {

    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean isUser() {
        return sender.equals("TE");
    }
}