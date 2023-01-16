import {
  Entity,
  Column,
  PrimaryColumn,
  ManyToMany,
  Check,
  JoinTable,
} from "typeorm/browser";
import { v4 as uuidv4 } from "uuid";
import { SortBy } from "../types";
import Tag from "./Tag";

@Entity("view")
@Check(`"name" <> ''`)
export default class View {
  constructor(name?: string) {
    this.name = name ?? "";
    this.id = uuidv4();
  }

  @PrimaryColumn("uuid")
  id!: string;

  @Column({
    type: "text",
  })
  name!: string;

  @Column({
    type: "text"
  })
  sortBy!: SortBy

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
    type: "text"
  })
  predicate!: string;

  @Column("text", { nullable: true })
  priorities!: string;
}
