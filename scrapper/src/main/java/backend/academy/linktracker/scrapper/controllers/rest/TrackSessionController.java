package backend.academy.linktracker.scrapper.controllers.rest;

import backend.academy.linktracker.scrapper.requests.SaveTrackSessionLinkRequest;
import backend.academy.linktracker.scrapper.responses.TrackSessionExistsResponse;
import backend.academy.linktracker.scrapper.responses.TrackSessionResponse;
import backend.academy.linktracker.scrapper.services.TrackSessionService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/track-session")
@AllArgsConstructor
public class TrackSessionController {

    private final TrackSessionService trackSessionService;

    @PostMapping("/{chatId}")
    public ResponseEntity<TrackSessionResponse> startSession(@PathVariable Long chatId) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .log("Received start track session request");

        TrackSessionResponse response = toResponse(trackSessionService.start(chatId));

        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("step", response.step())
                .log("Completed start track session request");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{chatId}")
    public ResponseEntity<TrackSessionResponse> getSession(@PathVariable Long chatId) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .log("Received get track session request");

        TrackSessionResponse response = toResponse(trackSessionService.getSession(chatId));

        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("step", response.step())
                .log("Completed get track session request");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{chatId}/exists")
    public ResponseEntity<TrackSessionExistsResponse> sessionExists(@PathVariable Long chatId) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .log("Received track session exists request");

        TrackSessionExistsResponse response = new TrackSessionExistsResponse(trackSessionService.exists(chatId));

        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("exists", response.exists())
                .log("Completed track session exists request");
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{chatId}/link")
    public ResponseEntity<TrackSessionResponse> saveLink(
            @PathVariable Long chatId, @Valid @RequestBody SaveTrackSessionLinkRequest request) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("link", request.link())
                .log("Received save track session link request");

        TrackSessionResponse response = toResponse(trackSessionService.saveLink(chatId, request.link()));

        log.atInfo()
                .addKeyValue("chatId", chatId)
                .addKeyValue("step", response.step())
                .addKeyValue("link", response.link())
                .log("Completed save track session link request");
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{chatId}")
    public ResponseEntity<Void> deleteSession(@PathVariable Long chatId) {
        log.atInfo()
                .addKeyValue("chatId", chatId)
                .log("Received delete track session request");

        trackSessionService.deleteSession(chatId);

        log.atInfo()
                .addKeyValue("chatId", chatId)
                .log("Completed delete track session request");
        return ResponseEntity.ok().build();
    }

    private TrackSessionResponse toResponse(backend.academy.linktracker.scrapper.entities.TrackSession session) {
        return new TrackSessionResponse(session.getChatId(), session.getStep(), session.getLink());
    }
}
