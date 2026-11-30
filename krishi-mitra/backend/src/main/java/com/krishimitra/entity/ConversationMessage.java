package com.krishimitra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "conversation_message", indexes = @Index(name = "idx_msg_conv", columnList = "conversation_id, createdAt"))
@Getter @Setter
public class ConversationMessage extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "conversation_id")
    private Conversation conversation;
    @Column(name = "msg_role", nullable = false, length = 12) private String role;           // USER | ASSISTANT
    @Column(columnDefinition = "TEXT", nullable = false) private String content;       // in farmer's language
    @Column(columnDefinition = "TEXT") private String englishContent;                  // pivot language
    private String intent;
    @Column(length = 300) private String agentsUsed;
    private boolean simulatedData;
}
