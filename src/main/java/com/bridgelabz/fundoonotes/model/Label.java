/*
 * Maps a user-owned label and its display name to a persistent record.
 */
package com.bridgelabz.fundoonotes.model;

import jakarta.persistence.*;
import java.util.Locale;

@Entity
@Table(name = "note_labels")
public class Label {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long ownerId;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(nullable = false, length = 180)
    private String nameKey;

    protected Label() {
    }

    public Label(Long ownerId, String name) {
        // Store the values needed by the label.
        this.ownerId = ownerId;
        rename(name);
    }

    public void rename(String value) {
        name = value.strip();
        nameKey = name.toLowerCase(Locale.ROOT);
    }

    public Long getId() { return id; }
    public String getName() { return name; }
}
