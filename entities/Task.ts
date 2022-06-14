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

  @Column()
  status!: Status;

  @Column()
  owner!: string;

  @Column()
  entry!: Date;

  @Column()
  title!: string;

  @Column({ nullable: true })
  start!: Date;

  @Column({ nullable: true })
  end!: Date;

  @Column({ nullable: true })
  due!: Date;

  @Column({ nullable: true })
  until!: Date;

  @Column({ nullable: true })
  wait!: Date;

  @Column({ nullable: true })
  modified!: Date;

  @Column({ nullable: true })
  scheduled!: Date;

  @Column({ nullable: true })
  recur!: string;

  @Column({ nullable: true })
  mask!: string;

  @Column({ nullable: true })
  imask!: number;

  @Column({ nullable: true })
  parent!: string;

  @Column({ nullable: true })
  project!: string;

  @Column({ nullable: true })
  priority!: string;

  @Column({ nullable: true })
  depends!: string[];

  @Column({ nullable: true })
  tags!: string[];

  @Column({ nullable: true })
  description!: string;

  @Column({ nullable: true })
  UDA!: object;
}
