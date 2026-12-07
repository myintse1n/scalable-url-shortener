package com.learning.shorturl.app.model.entity;

import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "short_urls")
public class ShortUrl {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@Column(nullable = false,length = 2048)
	private String originalUrl;
	
	@Column(unique = true,length = 8,nullable = false)
	private String shortCode;
	
	@CreationTimestamp
	@Column(nullable = false,updatable = false)	
	private LocalDateTime createdAt;
	
	private LocalDateTime expireAt;
	
	private long clickCount;

}
