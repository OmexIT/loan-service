package com.kifiya.assetfinance.common.model;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.relational.core.mapping.Column;

import java.time.Instant;

@Getter
@Setter(AccessLevel.PROTECTED)
public class Auditable<U> {
	@Column("created_by")
	@CreatedBy
	private U createdBy;

	@Column("created_on")
	@CreatedDate
	private Instant createdOn;

	@Column("last_modified_by")
	@LastModifiedBy
	private U lastModifiedBy;

	@Column("last_modified_on")
	@LastModifiedDate
	private Instant lastModifiedOn;
}
