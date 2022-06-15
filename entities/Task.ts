import { Entity, Column, PrimaryGeneratedColumn } from "typeorm/browser";

export type Status = "pending"
  | "deleted"
  | "completed"
  | "waiting"
  | "recurring";

@Entity('task')
export default class Task {
  @PrimaryGeneratedColumn("uuid")
  id!: string;

  @Column("text")
  status!: string;

  @Column("text")
  owner!: string;

  @Column("datetime")
  entry!: Date;

  @Column("text")
  title!: string;

  // @Column("datetime", { nullable: true })
  // start!: Date;

  // @Column("datetime", { nullable: true })
  // end!: Date;

  // @Column("datetime", { nullable: true })
  // due!: Date;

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

  // @Column("text", { nullable: true })
  // priority!: string;

  // @Column({ nullable: true })
  // depends!: string[];

  // @Column({ nullable: true })
  // tags!: string[];

  @Column("text", { nullable: true })
  description!: string;

  // @Column({ nullable: true })
  // UDA!: object;
}
