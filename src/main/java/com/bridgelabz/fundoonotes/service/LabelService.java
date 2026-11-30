/*
 * Manages a user's note labels and applies the rules for changing them.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.dto.LabelDtos.View;
import com.bridgelabz.fundoonotes.model.Label;
import com.bridgelabz.fundoonotes.repository.LabelRepository;
import java.util.List;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LabelService {
    private final LabelRepository labels;

    public LabelService(LabelRepository labels) {
        // Store the values needed by the label service.
        this.labels = labels;
    }

    @Transactional(readOnly = true)
    public List<View> list(Long owner) {
        // Collect the processed values into the list returned by this operation.
        return labels.findByOwnerIdOrderByNameKeyAsc(owner).stream().map(this::view).toList();
    }

    @Transactional
    public View create(Long owner, String name) {
        return save(new Label(owner, name));
    }

    @Transactional
    public View rename(Long owner, Long id, String name) {
        // Look up the label and validate the proposed name before saving the change.
        Label label = ownedLabel(owner, id);
        label.rename(name);
        return save(label);
    }

    @Transactional
    public void delete(Long owner, Long id) {
        // Remove the selected record from storage.
        labels.delete(ownedLabel(owner, id));
    }

    @Transactional
    public List<Label> resolveForAssignment(Long owner, Set<Long> ids) {
        // Resolve the requested label IDs for the account before attaching them to a note.
        if (ids.isEmpty()) {
            return List.of();
        }
        List<Label> found = labels.findByOwnerIdAndIdInOrderById(owner, ids);
        if (found.size() != ids.size()) {
            throw notFound();
        }
        return found;
    }

    View view(Label label) {
        return new View(label.getId(), label.getName());
    }

    private View save(Label label) {
        // Persist the label after applying the service's validation rules.
        try {
            // Persist the record so later requests can read the change.
            return view(labels.saveAndFlush(label));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A label already uses this name.");
        }
    }

    private Label ownedLabel(Long owner, Long id) {
        // Look up the label within the current account's set of labels.
        return labels.findByOwnerIdAndId(owner, id).orElseThrow(this::notFound);
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Label not found.");
    }
}
