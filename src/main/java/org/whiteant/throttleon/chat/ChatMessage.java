package org.whiteant.throttleon.chat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 벙에 참여한 사람끼리 나눈 메시지 */
@Entity
@Getter
@Table(indexes = @Index(columnList = "ride_id"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long rideId;

    @Column(nullable = false)
    private Long senderId;

    @Column(nullable = false, length = 300)
    private String text;

    @Column(nullable = false)
    private LocalDateTime sentAt;

    /** 운영자가 숨긴 메시지. 숨기지 않았으면 null */
    private LocalDateTime hiddenAt;

    public ChatMessage(Long rideId, Long senderId, String text, LocalDateTime sentAt) {
        this.rideId = rideId;
        this.senderId = senderId;
        this.text = text;
        this.sentAt = sentAt;
    }

    public void hide(LocalDateTime now) {
        hiddenAt = now;
    }
}
