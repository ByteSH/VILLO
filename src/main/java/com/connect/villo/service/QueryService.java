package com.connect.villo.service;

import com.connect.villo.dto.QueryCreateRequest;
import com.connect.villo.dto.QueryResponse;
import com.connect.villo.entity.UserQuery;
import com.connect.villo.repository.UserQueryRepository;
import com.connect.villo.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class QueryService {

    private static final String DEFAULT_TYPE = "CONTACT_SUPPORT";

    private final UserQueryRepository userQueryRepository;

    @Transactional
    public QueryResponse create(AuthUser user, QueryCreateRequest req) {
        String queryType = (req != null && StringUtils.hasText(req.queryType()))
                ? req.queryType().trim() : DEFAULT_TYPE;

        UserQuery query = UserQuery.builder()
                .phone(user.phone())
                .queryType(queryType)
                .build();

        return toResponse(userQueryRepository.save(query));
    }

    private QueryResponse toResponse(UserQuery q) {
        return new QueryResponse(q.getId(), q.getPhone(), q.getQueryType(), q.getCreatedAt());
    }
}
