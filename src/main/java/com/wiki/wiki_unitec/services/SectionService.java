package com.wiki.wiki_unitec.services;

import com.wiki.wiki_unitec.models.Section;
import com.wiki.wiki_unitec.models.dtos.content.SectionRequest;
import com.wiki.wiki_unitec.repositories.SectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SectionService {

    private final SectionRepository sectionRepository;

    public SectionService(SectionRepository sectionRepository) {
        this.sectionRepository = sectionRepository;
    }

    public List<Section> getAllSections() {
        return sectionRepository.findAll();
    }

    @Transactional
    public Section createSection(SectionRequest request) {
        Section section = new Section();
        section.setName(request.name());
        section.setDescription(request.description());
        
        return sectionRepository.save(section);
    }
}