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
        this.labels = labels;
    }

    @Transactional(readOnly = true)
    public List<View> list(Long owner) {
        return labels.findByOwnerIdOrderByNameKeyAsc(owner).stream().map(this::view).toList();
    }

    @Transactional
    public View create(Long owner, String name) {
        return save(new Label(owner, name));
    }

    @Transactional
    public View rename(Long owner, Long id, String name) {
        Label label = ownedLabel(owner, id);
        label.rename(name);
        return save(label);
    }

    @Transactional
    public void delete(Long owner, Long id) {
        labels.delete(ownedLabel(owner, id));
    }

    @Transactional
    public List<Label> resolveForAssignment(Long owner, Set<Long> ids) {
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
        try {
            return view(labels.saveAndFlush(label));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A label already uses this name.");
        }
    }

    private Label ownedLabel(Long owner, Long id) {
        return labels.findByOwnerIdAndId(owner, id).orElseThrow(this::notFound);
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Label not found.");
    }
}
