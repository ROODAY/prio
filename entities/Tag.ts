import {
  Entity,
  Column,
  Check,
  PrimaryColumn,
  ManyToMany,
  JoinTable,
} from "typeorm/browser";
import { v4 as uuidv4 } from "uuid";
import Task from "./Task";
import View from "./View";

@Entity("tag")
@Check(`"name" <> ''`)
export default class Tag {
  constructor(name: string) {
    this.name = name;
    this.id = uuidv4();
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
