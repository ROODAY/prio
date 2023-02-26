import {
  Entity,
  Column,
  CreateDateColumn,
  Check,
  PrimaryColumn,
  ManyToMany,
  JoinTable,
} from "typeorm/browser";
import * as Crypto from 'expo-crypto';
import Tag from "./Tag";

export type Status =
  | "pending"
  | "deleted"
  | "completed"
  | "waiting"
  | "recurring";

@Entity("task")
@Check(
  `"status" IN ('pending', 'deleted', 'completed', 'waiting', 'recurring')`
)
@Check(`"priority" IN ('H', 'M', 'L')`)
export default class Task {
  constructor(owner?: string) {
    this.owner = owner || "";
    this.id = Crypto.randomUUID();
  }

  @PrimaryColumn("uuid")
  id!: string;

  @Column({
    type: "text",
    default: "pending",
  })
  status!: Status;

  @Column("text")
  owner!: string;

  @CreateDateColumn()
  entry!: Date;

  @Column({
    type: "text",
    default: "",
  })
  title!: string;

  // @Column("datetime", { nullable: true })
  // start!: Date;

  // @Column("datetime", { nullable: true })
  // end!: Date;

  @Column("datetime", { nullable: true })
  due!: Date;

  @Column("text", { nullable: true })
  dueNotificationId!: string;

  // @Column("datetime", { nullable: true })
  // until!: Date;

  // @Column("datetime", { nullable: true })
  // wait!: Date;

  // @Column("datetime", { nullable: true })
  // modified!: Date;

  // @Column("datetime", { nullable: true })
  // scheduled!: Date;

  // @Column("text", { nullable: true })
  // recur!: string;

  // @Column("text", { nullable: true })
  // mask!: string;

  // @Column({ nullable: true })
  // imask!: number;

  // @Column("text", { nullable: true })
  // parent!: string;

  // @Column("text", { nullable: true })
  // project!: string;

  @Column("text", { nullable: true })
  priority!: string;

  // @Column({ nullable: true })
  // depends!: string[];

  @ManyToMany((type) => Tag, (tag) => tag.tasks, {
    cascade: ["insert"],
    eager: true,
  })
  @JoinTable({
    name: "task_tags",
    joinColumn: {
      name: "task",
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
    default: "",
  })
  description!: string;

  // @Column({ nullable: true })
  // UDA!: object;
}
