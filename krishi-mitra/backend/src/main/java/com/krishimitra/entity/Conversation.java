package com.krishimitra.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "conversation", indexes = @Index(name = "idx_conv_farmer_updated", columnList = "farmer_id, updatedAt"))
@Getter @Setter
public class Conversation extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "farmer_id")
    private Farmer farmer;
    @Column(length = 160) private String title;
    @Column(length = 5) private String language;
    @OneToMany(mappedBy = "conversation", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private List<ConversationMessage> messages = new ArrayList<>();
}
