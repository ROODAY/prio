import { Entity, Column, PrimaryColumn, ManyToMany, Check } from "typeorm/browser";
import { v4 as uuidv4 } from 'uuid';
import Tag from "./Tag";

@Entity('view')
@Check(`"name" <> ''`)
export default class View {

  constructor(name: string) {
    this.name = name;
    this.id = uuidv4();
  }

  @PrimaryColumn("uuid")
  id!: string;

  @Column({
    type: "text"
  })
  name!: string;

  @Column("datetime", { nullable: true })
  dueStart!: Date;

  @Column("datetime", { nullable: true })
  dueEnd!: Date;

  @Column("datetime", { nullable: true })
  @ManyToMany((type) => Tag, (tag) => tag.tasks)
  tags!: Tag[];

  @Column("text", { nullable: true })
  priorities!: string;
}
