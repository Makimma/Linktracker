package backend.academy.linktracker.scrapper.repository.orm.utils;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

public final class OrmPageUtils {

    private OrmPageUtils() {}

    public static PageRequest pageRequest(int limit, long offset) {
        return PageRequest.of(toPageNumber(limit, offset), limit, Sort.by(Sort.Direction.ASC, "id"));
    }

    public static PageRequest firstPageRequest(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive: limit=" + limit);
        }

        return PageRequest.of(0, limit, Sort.by(Sort.Direction.ASC, "id"));
    }

    private static int toPageNumber(int limit, long offset) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive: limit=" + limit);
        }
        if (offset < 0) {
            throw new IllegalArgumentException("offset must be non-negative: offset=" + offset);
        }
        if (offset % limit != 0) {
            throw new IllegalArgumentException(
                    "offset must be a multiple of limit: offset=" + offset + ", limit=" + limit);
        }

        return Math.toIntExact(offset / limit);
    }
}
