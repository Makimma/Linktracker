package backend.academy.linktracker.bot.clients.scrapper;

import backend.academy.linktracker.bot.exceptions.AlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.BadRequestException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.requests.AddLinkRequest;
import backend.academy.linktracker.bot.requests.RemoveLinkRequest;
import backend.academy.linktracker.bot.responses.LinkResponse;
import backend.academy.linktracker.bot.responses.ListLinksResponse;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
@AllArgsConstructor
public class ScrapperRestClient {

    private final ScrapperRestApi scrapperRestApi;

    public void createChat(Long id) {
        try {
            scrapperRestApi.createChat(id);
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();

            if (status == 400) {
                throw new BadRequestException("Invalid chat id");
            }

            if (status == 409) {
                throw new AlreadyExistsException("Chat already exists");
            }

            throw new RequestException("Failed to create chat in scrapper");
        } catch (RestClientException ex) {
            throw new UnavailableException("Scrapper is unavailable");
        }
    }

    public void deleteChat(Long id) {
        try {
            scrapperRestApi.deleteChat(id);
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();

            if (status == 400) {
                throw new BadRequestException("Invalid chat id");
            }

            if (status == 404) {
                throw new RequestException("Chat doesn't exist");
            }

            throw new RequestException("Failed to delete chat in scrapper");
        } catch (RestClientException ex) {
            throw new UnavailableException("Scrapper is unavailable");
        }
    }

    public ListLinksResponse getLinks(Long chatId) {
        try {
            return scrapperRestApi.getLinks(chatId);
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();

            if (status == 400) {
                throw new BadRequestException("Invalid chat id");
            }

            if (status == 404) {
                throw new RequestException("Chat doesn't exist");
            }

            throw new RequestException("Failed to get links from scrapper");
        } catch (RestClientException ex) {
            throw new UnavailableException("Scrapper is unavailable");
        }
    }

    public boolean chatExists(Long chatId) {
        try {
            scrapperRestApi.getLinks(chatId);
            return true;
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();

            if (status == 400) {
                throw new BadRequestException("Invalid chat id");
            }

            if (status == 404) {
                return false;
            }

            throw new RequestException("Failed to check chat in scrapper");
        } catch (RestClientException ex) {
            throw new UnavailableException("Scrapper is unavailable");
        }
    }

    public LinkResponse createLink(Long chatId, AddLinkRequest request) {
        try {
            return scrapperRestApi.createLink(chatId, request);
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();

            if (status == 400) {
                throw new BadRequestException("Invalid link request");
            }

            if (status == 404) {
                throw new RequestException("Chat doesn't exist");
            }

            if (status == 409) {
                throw new AlreadyExistsException("Link already tracked");
            }

            throw new RequestException("Failed to create link in scrapper");
        } catch (RestClientException ex) {
            throw new UnavailableException("Scrapper is unavailable");
        }
    }

    public LinkResponse deleteLink(Long chatId, RemoveLinkRequest request) {
        try {
            return scrapperRestApi.deleteLink(chatId, request);
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();

            if (status == 400) {
                throw new BadRequestException("Invalid link request");
            }

            if (status == 404) {
                throw new RequestException("Chat or link doesn't exist");
            }

            throw new RequestException("Failed to delete link in scrapper");
        } catch (RestClientException ex) {
            throw new UnavailableException("Scrapper is unavailable");
        }
    }
}
