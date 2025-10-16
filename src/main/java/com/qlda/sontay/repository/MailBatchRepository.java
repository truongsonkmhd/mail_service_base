package com.qlda.sontay.repository;

import com.qlda.sontay.domain.MailBatch;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MailBatchRepository extends MongoRepository<MailBatch, ObjectId> {
    List<MailBatch> findBySentFalseOrderByCreatedAtAsc();
}

