package backend.academy.linktracker.scrapper.entities;

import java.util.HashSet;
import java.util.Set;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "subscription",
    uniqueConstraints = @UniqueConstraint(columnNames = {
        "chat_id", "link_id"
    }))
@NoArgsConstructor
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chat_id", nullable = false)
    private TelegramChat telegramChat;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "link_id", nullable = false)
    private Link link;

    @ManyToMany
    @JoinTable(
        name = "subscription_tag",
        joinColumns = @JoinColumn(name = "subscription_id"),
        inverseJoinColumns = @JoinColumn(name = "tag_id")
    )
    private Set<Tag> tags = new HashSet<>();

    public Subscription(TelegramChat telegramChat, Link link) {
        this.telegramChat = telegramChat;
        this.link = link;
    }

    public Subscription(TelegramChat telegramChat, Link link, Set<Tag> tags) {
        this.telegramChat = telegramChat;
        this.link = link;
        this.tags = tags == null ? new HashSet<>() : new HashSet<>(tags);
    }

    public Subscription(Long id, TelegramChat telegramChat, Link link, Set<Tag> tags) {
        this.id = id;
        this.telegramChat = telegramChat;
        this.link = link;
        this.tags = tags == null ? new HashSet<>() : new HashSet<>(tags);
    }

    public void addTag(Tag tag) {
        tags.add(tag);
    }

    public void removeTag(Tag tag) {
        tags.remove(tag);
    }
}
