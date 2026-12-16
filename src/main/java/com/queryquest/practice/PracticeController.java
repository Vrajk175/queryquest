package com.queryquest.practice;

import com.queryquest.hints.HintService;
import com.queryquest.hints.WalletView;
import com.queryquest.progress.Badge;
import com.queryquest.progress.SessionProgress;
import com.queryquest.progress.TopBar;
import com.queryquest.question.Level;
import com.queryquest.question.Question;
import com.queryquest.question.QuestionService;
import com.queryquest.question.Topic;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

/** Server-rendered pages: the Practice list and the solve screen. */
@Controller
public class PracticeController {

    private final QuestionService questionService;
    private final DatasetPreviewService datasetPreviewService;
    private final HintService hintService;
    private final SessionProgress progress;

    public PracticeController(QuestionService questionService, DatasetPreviewService datasetPreviewService,
                              HintService hintService, SessionProgress progress) {
        this.questionService = questionService;
        this.datasetPreviewService = datasetPreviewService;
        this.hintService = hintService;
        this.progress = progress;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/practice";   // the landing page and Home dashboard come in Module 2
    }

    @GetMapping("/practice")
    public String practice(@RequestParam(required = false) String level,
                           @RequestParam(required = false) String topic,
                           Model model) {
        Optional<Level> selectedLevel = Level.fromParam(level);
        Optional<String> selectedTopic = Optional.ofNullable(topic).filter(t -> !t.isBlank());
        selectedLevel.ifPresent(progress::setLastLevel);

        List<Question> questions = questionService.findPublished(selectedLevel, selectedTopic);
        List<Topic> topics = questionService.allTopics();
        model.addAttribute("questions", questions);
        model.addAttribute("progress", progress);   // status icons: ${progress.status(q.id)}
        model.addAttribute("levels", Level.values());
        model.addAttribute("levelCounts", questionService.countByLevel());
        model.addAttribute("topics", topics);
        model.addAttribute("selectedLevel", selectedLevel.orElse(null));
        model.addAttribute("selectedTopic", selectedTopic.orElse(null));

        // Level panel: exactly one level selected (spec 5.5)
        selectedLevel.ifPresent(l -> {
            List<Question> all = questionService.findPublished(Optional.of(l), Optional.empty());
            model.addAttribute("levelPanel", new LevelPanel(l, hintService.wallet(l), solvedCount(all), all.size()));
        });
        // Topic panel: a topic selected and no level
        if (selectedLevel.isEmpty()) {
            selectedTopic.flatMap(slug -> topics.stream().filter(t -> t.getSlug().equals(slug)).findFirst())
                    .ifPresent(t -> model.addAttribute("topicPanel",
                            new TopicPanel(t, solvedCount(questions), questions.size())));
        }
        model.addAttribute("topbar", topBar(selectedLevel.orElse(null)));
        return "practice/list";
    }

    /**
     * Solve screen. level/topic are the Practice filters the user came from: they are kept
     * for the back link and for "Next question".
     */
    @GetMapping("/practice/{slug}")
    public String solve(@PathVariable String slug,
                        @RequestParam(required = false) String level,
                        @RequestParam(required = false) String topic,
                        Model model) {
        Question question = questionService.getPublished(slug);
        progress.setLastLevel(question.getLevel());
        String filterLevel = Level.fromParam(level).map(Level::getParam).orElse(null);
        String filterTopic = topic == null || topic.isBlank() ? null : topic;

        model.addAttribute("question", question);
        model.addAttribute("tables", datasetPreviewService.tablesFor(question.getDatasetSchema()));
        model.addAttribute("hintCount", question.getHints().size());
        model.addAttribute("openedHints", hintService.openedSteps(question));
        model.addAttribute("wallet", hintService.wallet(question.getLevel()));
        model.addAttribute("filterLevel", filterLevel);
        model.addAttribute("filterTopic", filterTopic);
        model.addAttribute("topbar", topBar(question.getLevel()));
        return "practice/solve";
    }

    /** "Next question": the next unsolved question after this one, within the same filters. */
    @GetMapping("/practice/next")
    public String next(@RequestParam String after,
                       @RequestParam(required = false) String level,
                       @RequestParam(required = false) String topic) {
        Optional<Level> lvl = Level.fromParam(level);
        Optional<String> top = Optional.ofNullable(topic).filter(t -> !t.isBlank());
        List<Question> list = questionService.findPublished(lvl, top);
        int start = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getSlug().equals(after)) start = i + 1;
        }
        // Look after the current question first, then wrap around to the start of the list.
        for (int k = 0; k < list.size(); k++) {
            Question q = list.get((start + k) % list.size());
            if (!q.getSlug().equals(after) && !progress.isSolved(q.getId())) {
                return "redirect:" + withFilters("/practice/" + q.getSlug(), lvl, top);
            }
        }
        return "redirect:" + withFilters("/practice", lvl, top);   // everything here is solved
    }

    private static String withFilters(String path, Optional<Level> level, Optional<String> topic) {
        UriComponentsBuilder b = UriComponentsBuilder.fromPath(path);
        level.ifPresent(l -> b.queryParam("level", l.getParam()));
        topic.ifPresent(t -> b.queryParam("topic", t));
        return b.encode().toUriString();
    }

    private int solvedCount(List<Question> questions) {
        return (int) questions.stream().filter(q -> progress.isSolved(q.getId())).count();
    }

    /** Top bar context = the given level, else the level used last; no level yet → no bulbs. */
    private TopBar topBar(Level level) {
        Level context = level != null ? level : progress.getLastLevel();
        return new TopBar(context == null ? null : hintService.wallet(context), progress.getXp());
    }

    // ---------- view models ----------

    public record LevelPanel(Level level, WalletView wallet, int solved, int total) {
        public int percent() {
            return total == 0 ? 0 : solved * 100 / total;
        }

        public Badge badge() {
            return Badge.earned(solved, total);
        }

        public Badge nextBadge() {
            return Badge.next(solved, total);
        }
    }

    public record TopicPanel(Topic topic, int solved, int total) {
        public int percent() {
            return total == 0 ? 0 : solved * 100 / total;
        }
    }
}
