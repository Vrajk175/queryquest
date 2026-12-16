package com.queryquest.practice;

import com.queryquest.question.Level;
import com.queryquest.question.Question;
import com.queryquest.question.QuestionService;
import java.util.Optional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** Server-rendered pages: the Practice list and the solve screen. */
@Controller
public class PracticeController {

    private final QuestionService questionService;
    private final DatasetPreviewService datasetPreviewService;

    public PracticeController(QuestionService questionService, DatasetPreviewService datasetPreviewService) {
        this.questionService = questionService;
        this.datasetPreviewService = datasetPreviewService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/practice";   // the landing page comes in a later module
    }

    @GetMapping("/practice")
    public String practice(@RequestParam(required = false) String level,
                           @RequestParam(required = false) String topic,
                           Model model) {
        Optional<Level> selectedLevel = Level.fromParam(level);
        Optional<String> selectedTopic = Optional.ofNullable(topic).filter(t -> !t.isBlank());

        model.addAttribute("questions", questionService.findPublished(selectedLevel, selectedTopic));
        model.addAttribute("levels", Level.values());
        model.addAttribute("levelCounts", questionService.countByLevel());
        model.addAttribute("topics", questionService.allTopics());
        model.addAttribute("selectedLevel", selectedLevel.orElse(null));
        model.addAttribute("selectedTopic", selectedTopic.orElse(null));
        return "practice/list";
    }

    @GetMapping("/practice/{slug}")
    public String solve(@PathVariable String slug, Model model) {
        Question question = questionService.getPublished(slug);
        model.addAttribute("question", question);
        model.addAttribute("tables", datasetPreviewService.tablesFor(question.getDatasetSchema()));
        model.addAttribute("hintCount", question.getHints().size());
        return "practice/solve";
    }
}
