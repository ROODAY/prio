import {
  Entity,
  Column,
  Check,
  PrimaryColumn,
  ManyToMany,
  JoinTable,
} from "typeorm/browser";
import * as Crypto from "expo-crypto";
import Task from "./Task";
import View from "./View";

@Entity("tag")
@Check(`"name" <> ''`)
export default class Tag {
  constructor(name: string) {
    this.name = name;
    this.id = Crypto.randomUUID();
  }

  @PrimaryColumn("uuid")
  id!: string;

  @Column({
    type: "text",
    default: "",
  })
  name!: string;

  @ManyToMany((type) => Task, (task) => task.tags)
  tasks!: Task[];

  @ManyToMany((type) => View, (view) => view.tags)
  views!: View[];
}
