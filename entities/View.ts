import {
  Entity,
  Column,
  PrimaryColumn,
  ManyToMany,
  Check,
  JoinTable,
} from "typeorm/browser";
import * as Crypto from "expo-crypto";
import { SortBy } from "../types";
import Tag from "./Tag";

@Entity("view")
@Check(`"name" <> ''`)
export default class View {
  constructor(name?: string) {
    this.name = name ?? "";
    this.id = Crypto.randomUUID();
    this.sortBy = SortBy.EntryDate;
  }

  @PrimaryColumn("uuid")
  id!: string;

  @Column({
    type: "text",
  })
  name!: string;

  @Column({
    type: "text",
  })
  sortBy!: SortBy;

  @Column("datetime", { nullable: true })
  dueStart!: Date;

  @Column("datetime", { nullable: true })
  dueEnd!: Date;

  @ManyToMany((type) => Tag, (tag) => tag.views, {
    cascade: ["insert"],
    eager: true,
  })
  @JoinTable({
    name: "view_tags",
    joinColumn: {
      name: "view",
      referencedColumnName: "id",
    },
    inverseJoinColumn: {
      name: "tag",
      referencedColumnName: "id",
    },
  })
  tags!: Tag[];

  @Column({
    type: "text",
  })
  predicate!: string;

  @Column({
    type: "text",
    nullable: true
  })
  customSortOrder!: string;

  @Column("text", { nullable: true })
  priorities!: string;
}
